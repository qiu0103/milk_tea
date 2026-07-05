# 网点销量榜（Redis ZSET）— 技术实现方案

**依据文档**：《网点销量榜-Redis需求规格.md》v1.0  
**文档版本**：1.0  
**编制日期**：2026-05-22  
**适用范围**：Spring Boot 3.2、Spring Data Redis（Lettuce）、MySQL、Vue3 管理端；在现有 `BranchSalesReportService` / `OrderService` 上增量改造。

---

## 1. 文档目的

落实 **Redis Key 设计、增量写路径、实时读 API、对账重建、大屏前端、配置与降级**，使 **当前周期** 销量榜满足实时大屏低延迟读取，且 **MySQL 保持权威源**。

---

## 2. 架构概览

```mermaid
flowchart TB
  subgraph write [写路径]
    Pay[OrderService.pay]
    Refund[OrderService.cancelPaidOrderWithinWindow]
    Import[OrderService 导入 PAID/退单]
    Pay --> RankWriter[BranchSalesRankRedisWriter]
    Refund --> RankWriter
    Import --> RankWriter
    RankWriter --> MySQL[(MySQL 权威源)]
    RankWriter --> Redis[(Redis ZSET + Hash)]
  end

  subgraph read [读路径]
    LiveAPI["GET .../daily-branch-top/live"]
    MysqlAPI["GET .../daily-branch-top"]
    Screen[BranchSalesLiveScreen.vue]
    Admin[BranchDailyTopView.vue]
    LiveAPI --> RankReader[BranchSalesRankRedisReader]
    RankReader --> Redis
    RankReader --> BranchRepo[BranchRepository 过滤 deleted]
    MysqlAPI --> ReportSvc[BranchSalesReportService]
    ReportSvc --> MySQL
    Screen --> LiveAPI
    Admin --> MysqlAPI
  end

  subgraph ops [运维]
    Reconcile[BranchSalesRankReconcileJob]
    Reconcile --> MySQL
    Reconcile --> Redis
  end
```

**双轨原则**：

| 场景 | 数据源 | 接口 |
|------|--------|------|
| HQ 管理端选日期查榜（含历史） | MySQL | `GET /api/admin/reports/daily-branch-top` |
| 实时大屏 / 当前周期高频刷新 | Redis | `GET /api/admin/reports/daily-branch-top/live` |

---

## 3. Redis 数据设计

### 3.1 Key 命名

前缀：`milktea:rank:branch:`

| 用途 | Key 模式 | 类型 | Member / Field | Value |
|------|----------|------|----------------|-------|
| 订单数榜 | `{prefix}{period}:{anchor}` | ZSET | `branchId`（字符串） | score = 订单数 |
| 成交总额 | `{prefix}{period}:{anchor}:amt` | Hash | `branchId` | 金额字符串（两位小数） |
| 幂等标记 | `{prefix}evt:{orderId}:{event}` | String | — | `1`，带 TTL |

**period / anchor 示例**（上海时区）：

| period | anchor 格式 | 示例 |
|--------|-------------|------|
| `DAY` | `yyyy-MM-dd` | `DAY:2026-05-22` |
| `WEEK` | 周一 `yyyy-MM-dd` | `WEEK:2026-05-19` |
| `MONTH` | 月初 `yyyy-MM-dd` | `MONTH:2026-05-01` |

完整 Key 示例：

```
milktea:rank:branch:DAY:2026-05-22          → ZSET
milktea:rank:branch:DAY:2026-05-22:amt      → Hash
milktea:rank:branch:evt:10086:PAID          → String（幂等，TTL 7d）
```

### 3.2 TTL

| Key 类型 | TTL | 说明 |
|----------|-----|------|
| 日榜 ZSET / Hash | 90 天 | 覆盖大屏误查近期历史 |
| 周榜 | 365 天 | |
| 月榜 | 730 天 | |
| 幂等 evt | 7 天 | 大于支付退单窗口即可 |

使用 `EXPIRE` 在每次写入后刷新 TTL。

### 3.3 并列排序（读时处理）

ZSET 同 score 时 member 字典序 ≠ `branchId` 数值序。**不**在 score 中编码 id（避免退单减分后整数误差）。

**读榜算法**：

1. `ZREVRANGE rankKey 0 {limit * 3}`（多取候选，默认 limit=3 则取 0～9）。
2. 批量 `HMGET amtKey` 取金额。
3. Java 侧排序：`(orderCount DESC, branchId ASC)`。
4. 过滤 `branches.deleted = false`（批量查 Branch）。
5. 取前 `limit` 条，赋 `rank = 1..n`。

---

## 4. 增量写路径

### 4.1 新增类

| 类 | 包路径 | 职责 |
|----|--------|------|
| `BranchSalesRankRedisWriter` | `service.rank` | 增量 ±1、金额 ±、幂等、TTL |
| `BranchSalesRankRedisReader` | `service.rank` | 读 ZSET + Hash、排序、补网点名 |
| `BranchSalesRankRebuilder` | `service.rank` | 按 MySQL 聚合全量重写 Key |
| `BranchSalesRankReconcileJob` | `service.rank` | 定时对账 |
| `BranchSalesRankProperties` | `config` | 开关、TTL、降级策略 |

### 4.2 增量方法签名

```java
public void applyPaidOrder(ShopOrder order);           // +1
public void applyCancelledAfterPay(ShopOrder order);   // -1，使用 order.paidAt
```

**内部步骤**（以 `applyPaidOrder` 为例）：

1. 若 `!properties.isEnabled()` → return。
2. 校验 `paidAt != null`、`branch != null`、`!branch.isDeleted()`。
3. 幂等：`SETNX milktea:rank:branch:evt:{orderId}:PAID`，失败则 return。
4. 计算三个 anchor：`day`、`monday`、`monthFirst`（复用 `BranchSalesReportService` 内时间窗逻辑，抽到 `ReportPeriodBounds` 工具类）。
5. 对每个周期：
   - `ZINCRBY rankKey branchId 1`
   - `HINCRBYFLOAT amtKey branchId totalAmount`（用字符串或 BigDecimal 转 double；金额精度要求高时可改用整数「分」存 Hash）
   - `EXPIRE rankKey / amtKey`
6. **异常捕获**：记录 `warn` 日志，不抛出让事务回滚。

### 4.3 挂钩点（OrderService）

| 方法 | 触发条件 | 调用 |
|------|----------|------|
| `pay` | `markPaidIfStillPending` 返回 `rows == 1` 后 | `applyPaidOrder(order)`，注意 `paidAt=now` |
| `pay` | 幂等分支 `fresh.status == PAID` | **不调用** |
| `cancelPaidOrderWithinWindow` | `markUserCancelledAfterPayIfStillPaid` 返回 `rows == 1` 后 | `applyCancelledAfterPay(order)` |
| 订单导入 `applyImportedOrderStatus` | 新状态 `PAID` 且原非 PAID | `applyPaidOrder` |
| 订单导入 | 新状态 `USER_CANCELLED_AFTER_PAY` 且原 `PAID` | `applyCancelledAfterPay` |

> 导入路径需在 [`OrderService`](backend/src/main/java/com/milktea/service/OrderService.java) 导入状态机处显式挂钩（约 `1184` 行附近 `switch (target)`）。

### 4.4 事务边界

```java
// OrderService.pay 内，MySQL 更新成功后：
markCartItemsPaidForOrder(orderId);
adjustUserPointsOrThrow(...);
branchSalesRankRedisWriter.applyPaidOrder(reloadOrder(orderId)); // 事务外或 afterCommit
```

推荐 **`TransactionSynchronizationManager.registerAfterCommit`** 调用 Writer，避免 Redis 已写但 DB 回滚。若 Redis 失败，依赖对账 job 修复。

---

## 5. 读路径 — 实时榜 API

### 5.1 Controller

在 [`AdminReportController`](backend/src/main/java/com/milktea/web/AdminReportController.java) 新增：

```java
@GetMapping("/daily-branch-top/live")
public DailyBranchTopLiveResponse liveBranchTop(
        @RequestParam(defaultValue = "DAY") ReportPeriod period,
        @RequestParam(defaultValue = "3") int limit
) {
    return branchSalesRankRedisReader.getLiveTop(period, limit);
}
```

### 5.2 当前周期校验

```java
LocalDate today = LocalDate.now(SHANGHAI);
PeriodBounds bounds = resolvePeriodBounds(period, today); // 锚点必须为 today 所在周期
// live 接口不接受 date 参数；period 切换仅 DAY/WEEK/MONTH
```

若产品后续允许 `date` 参数，则仅当 `date` 落在 **当前周期** 内才读 Redis，否则 422。

### 5.3 响应 DTO

在现有 [`DailyBranchTopResponse`](backend/src/main/java/com/milktea/web/dto/DailyBranchTopResponse.java) 基础上扩展或新增：

```java
public record DailyBranchTopLiveResponse(
        ReportPeriod period,
        LocalDate date,
        LocalDate periodStart,
        LocalDate periodEnd,
        List<DailyBranchTopItemDto> items,
        String source   // "REDIS" | "MYSQL_FALLBACK"
) {}
```

### 5.4 降级

`milktea.report.redis.fallback-to-mysql-on-read=true` 时：

- Redis 异常 → 调用 `BranchSalesReportService.getBranchTop(period, today, limit)`，`source=MYSQL_FALLBACK`。
- 默认 `false`，大屏宁可空态/503 也不拖慢 MySQL。

---

## 6. 对账与重建

### 6.1 Rebuilder

```java
public void rebuild(ReportPeriod period, LocalDate anchorDate);
public void rebuildCurrentAll(); // DAY+WEEK+MONTH 当前周期
```

实现：调用现有 `shopOrderRepository.findBranchSalesTopInRange(start, end, Integer.MAX_VALUE)` 或 **不限 limit 的聚合 SQL**，遍历结果：

```
DEL rankKey amtKey
ZADD / HSET 批量写入
EXPIRE
```

### 6.2 对账 Job

| 项 | 值 |
|----|-----|
| Cron | `0 30 2 * * *`（上海 02:30，可配置） |
| 范围 | 当前 DAY / WEEK / MONTH |
| 规则 | 每个 branch 比较 `orderCount` 与 `salesAmount`；任一不等 → `rebuild(period, anchor)` |
| 阈值 | 完全一致；或允许金额 ±0.01 |

### 6.3 首次部署

1. 配置 Redis 连接。
2. 执行 `rebuildCurrentAll()`（启动 Runner 或运维脚本）。
3. 打开 `milktea.report.redis.enabled=true`。

---

## 7. 依赖与配置

### 7.1 Maven

[`backend/pom.xml`](backend/pom.xml) 增加：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

### 7.2 application.yml

```yaml
spring:
  data:
    redis:
      host: ${REDIS_HOST:159.75.123.224}
      port: ${REDIS_PORT:6379}
      password: ${REDIS_PASSWORD:}
      timeout: 2s

milktea:
  report:
    redis:
      enabled: ${MILKTEA_REPORT_REDIS_ENABLED:true}
      key-prefix: milktea:rank:branch:
      fallback-to-mysql-on-read: false
      ttl-days:
        day: 90
        week: 365
        month: 730
      reconcile-cron: "0 30 2 * * *"
      reconcile-zone: Asia/Shanghai
```

### 7.3 RedisTemplate 配置

- Key：`StringRedisSerializer`
- ZSET value / Hash value：`StringRedisSerializer`（branchId、金额均字符串）
- 注入 `StringRedisTemplate` 即可，无需 JSON 序列化。

### 7.4 本地开发

[`docs/快速启动说明.md`](docs/快速启动说明.md) 补充：可选 `docker run -p 6379:6379 redis:7`；未启 Redis 时设 `MILKTEA_REPORT_REDIS_ENABLED=false`。

---

## 8. 管理端 — 实时大屏

### 8.1 新增文件

| 文件 | 说明 |
|------|------|
| `admin-web/src/views/BranchSalesLiveScreen.vue` | 全屏 Top3，5 秒轮询 live API |

### 8.2 路由

```javascript
{
  path: 'branch-sales-live',
  name: 'branch-sales-live',
  component: () => import('../views/BranchSalesLiveScreen.vue'),
  meta: { hqOnly: true, fullscreen: true }
}
```

### 8.3 菜单

[`LayoutView.vue`](admin-web/src/views/LayoutView.vue) 总部菜单增加「销量实时大屏」，与「网点销量榜」并列。

### 8.4 页面要点

| 元素 | 实现 |
|------|------|
| 周期 | `el-radio-group`：日/周/月 |
| 数据 | `setInterval(load, 5000)` + `onUnmounted` 清理 |
| API | `GET /admin/reports/daily-branch-top/live?period=&limit=3` |
| 样式 | 大字号名次/店名/数字；深色背景；`100vh` 布局 |
| 空态 | 「当前周期暂无成交」 |

[`BranchDailyTopView.vue`](admin-web/src/views/BranchDailyTopView.vue) **不改** 或仅加跳转大屏按钮（P2）。

---

## 9. 实现步骤（开发顺序）

1. **配置** — `pom.xml`、`RedisConfig`、`BranchSalesRankProperties`、`application.yml`。
2. **工具类** — 抽取 `ReportPeriodBounds`（与 `BranchSalesReportService` 共用周期边界）。
3. **Writer** — 单元测试：mock Redis，`applyPaidOrder` / 幂等 / 退单。
4. **OrderService 挂钩** — pay、退单、导入；`afterCommit`。
5. **Reader** — 并列排序、deleted 过滤、补 `branchName`（`BranchRepository.findAllById`）。
6. **Rebuilder + 启动 warm-up** — `ApplicationRunner` 可选。
7. **Controller** — `live` 接口；集成测试。
8. **ReconcileJob** — 定时对账。
9. **BranchSalesLiveScreen.vue** — 路由、菜单、联调。
10. **文档** — 更新快速启动说明 Redis 段落。

---

## 10. 测试建议

### 10.1 单元测试

- 幂等：同一 `orderId` 两次 `applyPaidOrder` → ZSET 只 +1。
- 退单：+1 后 `-1` → score 回 0。
- 并列：branch 2 与 branch 10 同分 → id 2 在前。

### 10.2 集成测试（Testcontainers Redis 可选）

- 支付 3 笔不同网点 → live API 顺序正确。
- 删 Redis Key → rebuild → 与 MySQL 一致。
- `enabled=false` → Writer 空操作。

### 10.3 压测（可选）

- live API 100 QPS × 1 分钟，P95 &lt; 100ms（本地 Redis）。

---

## 11. 风险与对策

| 风险 | 对策 |
|------|------|
| Redis 与 MySQL 不一致 | afterCommit 写 + 定时对账 + 手动 rebuild |
| 导入/批量写遗漏 | 导入 switch 显式挂钩；对账兜底 |
| 金额浮点误差 | Hash 存「分」整数，展示再 /100 |
| Redis 宕机 | 写路径跳过；读路径 503 或 MySQL 降级（可配置） |
| 已删网点仍在榜 | 读时过滤；对账时可 ZREM |

---

## 12. 文档修订记录

| 版本 | 日期 | 说明 |
|------|------|------|
| 1.0 | 2026-05-22 | 初稿：ZSET 增量写、live API、大屏、对账重建 |
