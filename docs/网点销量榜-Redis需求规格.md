# 网点销量榜（Redis ZSET）— 需求规格

**关联文档**：《网点日销榜-需求规格.md》v1.0、《网点日销榜-技术实现方案.md》v1.0  
**文档版本**：1.0  
**编制日期**：2026-05-22  
**适用范围**：Spring Boot 后端、Redis、Vue3 管理端（总部实时大屏）；在既有 MySQL 订单聚合能力上 **增量** 引入 Redis 读优化层。

---

## 1. 背景与目标

### 1.1 背景

首版网点销量榜采用 **MySQL 实时聚合**，满足 HQ 管理端低频查询与历史日期审计。随着订单量上升至 **百万级**，以及 **实时大屏**（3～10 秒刷新）场景出现，重复执行聚合 SQL 将带来 DB 压力与延迟抖动。

### 1.2 目标

- 引入 **Redis Sorted Set（ZSET）** 作为 **当前统计周期** 的销量榜读优化层。
- **MySQL 仍为权威数据源**；Redis 通过订单支付/退单事件增量维护。
- 提供 **低延迟只读 API**，供实时大屏高频刷新（P95 &lt; 100ms，不含网络）。
- **历史周期**（非当前日/周/月）查询 **仍走 MySQL**，保证可对账与回溯。
- 统计口径与首版 **完全一致**（`PAID` 笔数排名、`paid_at` 上海自然日/周/月、`deleted=false` 网点、并列按 `branchId` 升序决胜）。

### 1.3 包含

| 领域 | 说明 |
|------|------|
| Redis 写路径 | 支付成功、支付后退单、管理端订单导入（写入 `PAID` / `USER_CANCELLED_AFTER_PAY`）时更新 ZSET + 金额 Hash |
| Redis 读路径 | 总部专用 **实时榜 API**；仅服务 **当前日 / 当前周 / 当前月** |
| 对账修复 | 定时任务以 MySQL 聚合为准校验 Redis，发现偏差可重建 |
| 部署配置 | Redis 连接、Key TTL、开关（可降级为纯 MySQL） |
| 实时大屏 | 管理端新增全屏页面（或独立路由），自动轮询实时榜 API |

### 1.4 不在本文档范围

- 用 Redis **完全替代** MySQL 存储订单（不做）。
- 顾客端排名展示、网点账号看榜（二期）。
- WebSocket/SSE 推送（二期可选；本期轮询即可）。
- Elasticsearch、预聚合表、数仓。
- 修改排名口径（仍按订单数，非营业额排名）。

---

## 2. 术语

| 术语 | 说明 |
|------|------|
| 权威源 | MySQL `orders` + `branches`；对账与历史查询以此为准 |
| 读优化层 | Redis ZSET（订单数）+ Hash（成交总额） |
| 当前周期 | 相对 **Asia/Shanghai** 的「今天」「本周（周一至周日）」「本月」 |
| 历史周期 | 任意已结束的日/周/月，或当前周期之前的锚点日期 |
| 实时榜 | 只读 Redis 组装出的 Top N 列表 |
| 增量事件 | 使榜单分数 ±1 的业务动作：支付成功、支付后退单、导入变更 |

---

## 3. 统计规则（继承首版）

以下规则与《网点日销榜-需求规格.md》**完全一致**，Redis 层不得改变口径。

### 3.1 计入销量

| 条件 | 是否计入 |
|------|----------|
| `status = PAID` | **是** |
| `status = USER_CANCELLED_AFTER_PAY` | **否** |
| 其他状态 | **否** |

### 3.2 时间归属

- 以 **`paid_at`** 落入的上海时区 **日 / 周 / 月** 归属对应周期 Key。
- 周锚点：该周 **周一**（与现有 `BranchSalesReportService` 一致）。
- 月锚点：该月 **1 日**。

### 3.3 网点范围

- 参与排名：`branches.deleted = false`。
- 已删网点：**读榜时过滤**；若 Redis 中仍有历史增量，对账任务可清理。

### 3.4 排序与并列

- 主排序：订单数 **降序**。
- 次排序：`branchId` **升序**。
- Top N 严格最多 N 条（并列时按 id 决胜）。

### 3.5 成交总额

- 展示字段，不参与排序；Redis Hash 维护 `salesAmount`，与 MySQL `SUM(total_amount)` 口径一致。

---

## 4. 功能需求

### 4.1 Redis 写路径

| ID | 描述 | 优先级 |
|----|------|--------|
| RPT-REDIS-W01 | 顾客支付成功（`markPaidIfStillPending` 影响行数 = 1）时，按 `paid_at` 更新 **日/周/月** 三套 ZSET **+1**，对应 Hash **+total_amount** | P0 |
| RPT-REDIS-W02 | 支付后退单成功（`markUserCancelledAfterPayIfStillPaid` 影响行数 = 1）时，按原 `paid_at` 对应周期 **-1** / **-total_amount** | P0 |
| RPT-REDIS-W03 | 管理端订单导入写入 `PAID` 或从 `PAID` 改为 `USER_CANCELLED_AFTER_PAY` 时，同样触发增量（与线上下单一致） | P0 |
| RPT-REDIS-W04 | 幂等：同一订单同一事件 **不得重复** 计数（支付接口重复调用、导入重复执行） | P0 |
| RPT-REDIS-W05 | 增量时若网点 `deleted=true`，**不写** Redis（或写后在读/对账时忽略） | P1 |
| RPT-REDIS-W06 | Redis 不可用时不阻塞主业务：写 MySQL 成功即可，Redis 失败记录日志并进入补偿队列/待对账 | P0 |

### 4.2 Redis 读路径 — 实时榜 API

| ID | 描述 | 优先级 |
|----|------|--------|
| RPT-REDIS-R01 | 新增 `GET /api/admin/reports/daily-branch-top/live`，总部专用 | P0 |
| RPT-REDIS-R02 | 参数：`period`（`DAY`/`WEEK`/`MONTH`，默认 `DAY`）、`limit`（默认 3，上限 10） | P0 |
| RPT-REDIS-R03 | **仅允许查询当前周期**；若请求锚点落在历史周期 → **422** | P0 |
| RPT-REDIS-R04 | 响应结构与现有 `DailyBranchTopResponse` 一致，增加 `source: "REDIS"` 字段 | P0 |
| RPT-REDIS-R05 | Redis 无数据或 Key 不存在时返回 **空列表**，不报错（大屏展示空态） | P0 |
| RPT-REDIS-R06 | Redis 不可用时可配置降级：返回 **503** 或回源 MySQL（`source: "MYSQL_FALLBACK"`） | P1 |

### 4.3 既有 MySQL 接口

| ID | 描述 | 优先级 |
|----|------|--------|
| RPT-REDIS-M01 | 现有 `GET /api/admin/reports/daily-branch-top` **保持不变**，继续服务 HQ 管理端 **任意历史日期** 与对账 | P0 |
| RPT-REDIS-M02 | 管理端「网点销量榜」页 **默认仍调 MySQL 接口**（可选切换「当前周期走 Redis」为 P2） | P1 |

### 4.4 对账与初始化

| ID | 描述 | 优先级 |
|----|------|--------|
| RPT-REDIS-S01 | 提供 **全量重建** 能力：按 MySQL 聚合结果重写指定周期的 Redis Key（运维/部署/对账用） | P0 |
| RPT-REDIS-S02 | 定时任务（建议每日凌晨）：对 **当前日、当前周、当前月** 执行 MySQL vs Redis 比对，偏差超阈值则自动 rebuild | P1 |
| RPT-REDIS-S03 | 首次启用 Redis 时，对三个当前周期 Key 执行 **warm-up 重建** | P0 |

### 4.5 实时大屏（管理端）

| ID | 描述 | 优先级 |
|----|------|--------|
| RPT-REDIS-UI01 | 新增「销量实时大屏」路由，仅 `ADMIN_HQ` 可见 | P0 |
| RPT-REDIS-UI02 | 支持日/周/月切换；**仅展示当前周期**（无日期选择器） | P0 |
| RPT-REDIS-UI03 | 每 **5 秒** 自动刷新（可配置）；loading 不闪烁整页 | P0 |
| RPT-REDIS-UI04 | 展示 Top3：名次、网点名、订单数、成交总额；无数据空态 | P0 |
| RPT-REDIS-UI05 | 全屏布局，适配 1920×1080 大屏 | P1 |

### 4.6 权限与安全

| ID | 描述 | 优先级 |
|----|------|--------|
| RPT-REDIS-SEC01 | 实时榜 API 与 MySQL 榜 API 相同：`@PreAuthorize("hasRole('ADMIN_HQ')")` | P0 |
| RPT-REDIS-SEC02 | 不暴露 Redis Key 或内部结构给前端 | P0 |

---

## 5. 非功能需求

| ID | 说明 |
|----|------|
| NFR-REDIS-01 | 实时榜 API P95 **&lt; 100ms**（应用内，不含 Redis 网络时延） |
| NFR-REDIS-02 | 支付/退单主链路因 Redis 失败 **不得** 回滚 MySQL 事务 |
| NFR-REDIS-03 | Redis Key 设置 TTL：日 Key **90 天**，周 Key **365 天**，月 Key **730 天**（可调） |
| NFR-REDIS-04 | 支持通过配置 `milktea.report.redis.enabled=false` **关闭 Redis**，系统仍可运行 |
| NFR-REDIS-05 | 对账 job 可手动触发（管理端或 actuator/内部 API，仅运维） |

---

## 6. 验收要点

1. **支付**：网点 A 今日第 1 笔支付成功后 5 秒内，实时榜 API 返回 A 的 `orderCount` 增加 1、`salesAmount` 增加对应金额。
2. **退单**：支付后 3 分钟内退单成功，实时榜对应周期 A 的计数与金额 **回退**。
3. **并列**：A、B 同为 10 单且 `A.id < B.id` 时，A 名次高于 B；Top3 严格 3 条。
4. **历史拒绝**：实时榜 API 传历史 `date` 或非当前周/月 → **422**。
5. **MySQL 接口**：查询昨日排名仍正确，与 Redis 当前周期互不影响。
6. **幂等**：同一订单重复支付接口（已 PAID）→ Redis **不重复 +1**。
7. **导入**：管理端导入 `PAID` 订单后 Redis 与 MySQL 聚合一致。
8. **对账**：人为删 Redis Key 后执行 rebuild → 与 MySQL 一致。
9. **降级**：停 Redis 后支付仍成功；实时榜 API 按配置返回 503 或 MySQL 回退。
10. **大屏**：总部可见、5 秒刷新；网点账号 **403** / 无菜单。

---

## 7. 与其他文档的关系

- **统计口径**：《网点日销榜-需求规格.md》
- **MySQL 首版实现**：《网点日销榜-技术实现方案.md》
- **Redis 技术落地**：《网点销量榜-Redis技术实现方案.md》
- **订单状态机**：不改变现有 `OrderService` 业务规则，仅 **追加** Redis 副作用

---

## 8. 文档修订记录

| 版本 | 日期 | 说明 |
|------|------|------|
| 1.0 | 2026-05-22 | 初稿：Redis ZSET 读优化层、实时大屏、MySQL 权威源 |
