# 分店（Branch）功能 — 技术实现方案

**文档版本**：1.1  
**编制日期**：2026-05-18  
**依据文档**：《Branch分店-需求说明》v1.1  
**适用范围**：在现有 Spring Boot 后端、uni-app 顾客端、Vue3 管理端与 MySQL 上的增量实现。

---

## 1. 文档目的与命名约定

本文档给出 **分店（Branch）** 的数据模型、**总部管理员 / 网点账号** 鉴权模型、接口要点、迁移步骤与前后端改造清单，供开发与联调使用。

- **业务语义**：管理端菜单称 **网点**；模型仍为 **分店（Branch）**。  
- **英文命名**：统一使用 **`Branch`** / **`branch`** / **`branchId`** / 表 **`branches`**。  
- **禁止混淆**：现有 `ShopOrder` 表示购物订单（表 `orders`），**不是**分店实体。  
- **管理端登录**：网点账号与总部管理员共用 **同一 Web 入口**；权限由 **角色 + 绑定的 `branch_id`** 区分。

---

## 2. 现状与改造原则

| 模块 | 现状（摘要） | 改造方向 |
|------|----------------|----------|
| `Product` | `inventory`、`daily_inventory` 在商品表上，全局一份 | 库存迁至「分店 × 商品」表；商品表可保留字段作迁移过渡或模板默认值（最终以分店表为准扣减） |
| `ShopOrder`（`orders`） | 无分店外键 | 增加 `branch_id`，NOT NULL（迁移后） |
| `CartItem` | 按 `user_id` 等维度 | 增加 `branch_id`，查询与加购均带分店 |
| 顾客 API | 商品/购物车/订单未传分店 | 统一传入 `branchId`（推荐 Query 或 Header，全文一致） |
| 管理端 API | 全局商品与订单 | **总部**：网点 CRUD、创建网点账号、全局商品主档、可选查看全部订单。**网点账号**：强制 `branch_id = 登录用户绑定`，仅能访问本网点 `branch_products` 与订单查询 |
| 用户 / 角色 | 常为 `CUSTOMER` / `ADMIN` | 扩展：`ADMIN_HQ`（总部后台）、`ADMIN_BRANCH`（网点后台）；或使用单一 `ADMIN` + `branch_id` 是否为空区分 |

---

## 3. 数据模型

### 3.1 表 `branches`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增 |
| name | VARCHAR | 分店名称，必填 |
| code | VARCHAR，UNIQUE 可空 | 店内编码、打印用 |
| address | VARCHAR，可空 | |
| phone | VARCHAR，可空 | |
| status | ENUM/VARCHAR | 如 `OPEN` / `CLOSED`（停业） |
| sort_order | INT，默认 0 | 列表排序 |
| created_at / updated_at | DATETIME | |
| deleted / deleted_at | 可选 | 逻辑删除时分店档案保留 |

索引：`status`，必要时 `(status, sort_order)`。

### 3.2 表 `branch_products`（建议名）

表达 **某分店对某商品的库存与可选可售标志**。

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | |
| branch_id | BIGINT FK → branches.id | NOT NULL |
| product_id | BIGINT FK → products.id | NOT NULL |
| inventory | INT | 当前可售库存 |
| daily_inventory | INT | 与日销上限语义对齐现有 `Product.daily_inventory` |
| shelf_status | ENUM 可选 | 该分店是否可售；若不启用可与全局上架合并判断 |
| created_at / updated_at | | |
| version | INT 可选 | 乐观锁 |

**唯一约束**：`UNIQUE(branch_id, product_id)`。

索引：`branch_id`，`product_id`，`(branch_id, product_id)`。

### 3.3 表 `orders`（`ShopOrder`）

新增：

| 字段 | 类型 | 说明 |
|------|------|------|
| branch_id | BIGINT FK → branches.id | NOT NULL（迁移完成后） |

索引：`branch_id`，`(branch_id, created_at)` 便于后台按店分页。

`order_no` 仍为 **全局 UNIQUE**。

### 3.4 表 `cart_items`（`CartItem`）

新增：

| 字段 | 类型 | 说明 |
|------|------|------|
| branch_id | BIGINT FK → branches.id | NOT NULL |

**唯一性 / 合并行逻辑**：原「同一用户 + 同一商品 + 同一规格 JSON」的合并键须 **加上 `branch_id`**。

### 3.5 表 `products`

- **短期**：迁移脚本将原 `inventory` / `daily_inventory` 写入默认分店的 `branch_products` 行。  
- **长期**：可考虑废弃商品表上的库存字段（仅保留全局上架、软删除、规格与价格），避免双写；若过渡期保留，以 `branch_products` 为下单真相来源。

### 3.6 表 `users`（后台用户扩展）

在既有顾客 / 管理员模型上扩展网点账号（具体列名可与现有 `Role` 枚举对齐）：

| 字段 | 类型 | 说明 |
|------|------|------|
| role | ENUM/VARCHAR | 需能区分 **顾客 / 总部后台 / 网点后台**（如 `CUSTOMER`、`ADMIN_HQ`、`ADMIN_BRANCH`） |
| branch_id | BIGINT FK，可空 | **仅网点后台账号必填**，且唯一绑定一个网点；总部后台为 `NULL` |

约束建议：`ADMIN_BRANCH` 时 `branch_id` **NOT NULL**；`ADMIN_HQ` 时 `branch_id` **NULL**。登录签发 JWT 时将 `branchId`（或 `null`）写入声明。

**安全**：所有 `/api/admin/**` 中依赖网点的接口，对 `ADMIN_BRANCH` **忽略** 客户端传入的路径或 Query 中的他人 `branchId`，仅以令牌中的绑定为准。

---

## 4. 后端模块划分（增量）

| 模块 | 职责 |
|------|------|
| **branch** | `Branch` 实体、Repository；顾客分校验（存在且 OPEN）；**仅总部** 管理端 CRUD |
| **branch-account** | 总部在网点下创建 / 重置密码；密码哈希与现有管理员一致 |
| **branch-product** | `BranchProduct` 维护、按店列表、批量初始化新店默认库存（可选） |
| **auth / security** | `ADMIN_BRANCH` 强制数据域；Spring Security 鉴权后在 Service 层注入「当前网点 id」 |
| **product（顾客）** | 列表/详情根据 `branchId` join 或二次查询 `branch_products`，返回该店库存与可售状态 |
| **cart** | 所有查询与合并键含 `branchId` |
| **order** | 创建订单时写入 `branch_id`；库存扣减、回补、`STOCK_ERROR` 等均针对对应 `branch_products` 行 |

---

## 5. REST API 要点

路径前缀与现有项目保持一致（如 `/api`）；以下为资源级语义。

### 5.1 顾客端（需登录）

| 接口 | 说明 |
|------|------|
| `GET /api/branches` | 仅返回 `OPEN` 分店列表（可分页）；字段含 id、name、address、phone 等 |
| `GET /api/products` | **必填** `branchId`；过滤全局上架 + 该店可售 + 返回该店库存 |
| `GET /api/products/{id}` | 同上 |
| 购物车相关 | **必填** `branchId`；实体层按用户 + branch 隔离 |
| `POST /api/orders`（或等价创建接口） | body 或上下文含 `branchId`，与购物车分店一致并服务端二次校验 |
| `GET /api/orders`、`GET /api/orders/{id}` | 响应体增加 `branchId`、`branchName`（或嵌套对象） |

**校验**：`branchId` 不存在或非 OPEN → **422** 或 **404**，前后端约定统一。

### 5.2 管理端

#### 5.2.1 总部管理员（`ADMIN_HQ`）

| 接口 | 说明 |
|------|------|
| `GET/POST/PUT/PATCH /api/admin/branches` | 网点 CRUD；停业即 `CLOSED` |
| `POST /api/admin/branches/{id}/accounts`（示例路径） | 为该网点创建登录账号（用户名、初始密码）；同一网点账号数策略与需求一致（推荐一对一） |
| `POST /api/admin/branches/{id}/accounts/reset-password` | 重置该网点账号密码 |
| `GET /api/admin/branches/{id}/products` | 某网点商品库存列表 |
| `PUT /api/admin/branches/{id}/products/{productId}` | 更新该网点库存、日库存、可选分店上架 |
| `GET/POST/PUT/... /api/admin/products` | **全局商品主档**（新建、编辑、全局上下架、软删除等）：仅总部 |
| `GET /api/admin/orders` | 支持可选 `branchId` 筛选；不传则查全部 |

#### 5.2.2 网点账号（`ADMIN_BRANCH`）

| 接口 | 说明 |
|------|------|
| `GET /api/admin/my-branch/products`（或固定 `{id}` 但 id 取自令牌） | 仅返回 **令牌绑定网点** 的 `branch_products` 列表 |
| `PUT /api/admin/my-branch/products/{productId}` | 仅更新 **本网点** 库存与日库存、可选分店上架 |
| `GET /api/admin/my-branch/orders` | 等价于 `WHERE branch_id = 令牌.branchId`，**禁止** Query 指定其他网点 |
| `GET /api/admin/my-branch/orders/{orderId}` | 详情校验订单 `branch_id` 与令牌一致，否则 **403** |

网点账号调用 **5.2.1** 中带 `{id}` 且 `id ≠ 本网点` 的接口应统一 **403**。是否单独提供「只读商品主档列表」供网点对照 SKU，由前端与产品决定（可复用简化 DTO 列表，不包含敏感总部字段）。

---

## 6. 事务与并发

- **创建订单**：在同一事务中完成：`orders` / `order_items` 写入 + `branch_products.inventory` 扣减（及日销量逻辑若存在）。  
- **并发**：对 `branch_products` 按 `(branch_id, product_id)` 使用 **SELECT … FOR UPDATE** 或 **乐观锁 version**，与现有 `OrderService` 风格对齐。  
- **取消 / 退款**：按订单 `branch_id` 回补库存。

---

## 7. 数据迁移步骤（建议）

1. 建表 `branches`、`branch_products`。  
2. 插入默认分店：`id = 1`（或自增后记录 ID），名称如「默认分店」。  
3. `ALTER TABLE orders ADD COLUMN branch_id ...`，历史行 `UPDATE orders SET branch_id = 1`。  
4. `ALTER TABLE cart_items ADD COLUMN branch_id ...`，历史行设为 `1`（或清空购物车，按运维接受度选择）。  
5. 为每个 `products` 行插入 `branch_products(branch_id=1, product_id, inventory, daily_inventory, ...)`，数据源自当前 `products.inventory` / `daily_inventory`。  
6. `ALTER TABLE users`：扩展角色枚举、`branch_id`（可空）；将存量 **`ADMIN` 且未绑定网点** 的记录升级为 **`ADMIN_HQ`**（总部后台）。  
7. 应用发布：新代码以 `branch_products` 为准扣减；验证后择机移除 `products` 上库存字段（可选）。

---

## 8. 前端改造清单

### 8.1 uni-app 顾客端

- Pinia / `uni.storage` 保存 `currentBranchId`（及展示用 name）。  
- 入口页或「我的」增加分店选择；切换时刷新商品列表与购物车 Tab。  
- 封装 `request`：自动附加 `branchId`（或 Header `X-Branch-Id`）。  

### 8.2 Vue 管理端

- **路由与菜单**：登录后解析 JWT 角色；`ADMIN_HQ` 可见「网点管理」、全局商品、全量订单等；`ADMIN_BRANCH` **仅** 可见「商品管理（本网点）」「订单查询」及个人设置/退出等。  
- **路由守卫**：无权限路由直接跳转 403 页或首页。  
- **网点管理（总部）**：列表 + 表单 + 「创建网点账号 / 重置密码」操作入口。  
- **总部 — 商品**：全局商品主档维护；可选嵌入「按网点维护库存」入口（跳转带 `branchId` 的 `branch_products` 维护页）。  
- **总部 — 订单**：列表筛选器按网点。  
- **网点账号 — 商品**：页面数据源调用 `my-branch/products`，无网点下拉框。  
- **网点账号 — 订单**：数据源调用 `my-branch/orders`，无网点筛选器。

---

## 9. 实施顺序建议

| 阶段 | 内容 |
|------|------|
| P1 | 数据库 DDL + `Branch`/`BranchProduct`；`users` 扩展角色与 `branch_id`；迁移与默认网点 |
| P2 | JWT 声明扩展；Spring Security 区分 `ADMIN_HQ` / `ADMIN_BRANCH`；服务端强制网点数据域 |
| P3 | 管理端：网点管理模块 + 网点账号创建/重置密码；总部全局商品与按网点库存 UI |
| P4 | 管理端：网点登录菜单裁剪 + `my-branch` 系列接口联调 |
| P5 | 顾客端网点选择与 `branchId`；购物车与下单扣减 |
| P6 | 报表/导出含网点字段（若有） |

---

## 10. 测试建议

- 集成测试：两网点、同一商品不同库存；并发下单扣减正确。  
- **权限**：网点账号携带篡改过的 `branchId` Query / Path 访问总部接口或其他网点数据 → **403**。  
- **菜单**：网点账号直接访问总部路由 URL → 前端阻止或后端 403。  
- 回归：单分店迁移后，原有下单与支付流程仍通过；原 ADMIN 升级为 `ADMIN_HQ` 行为不变。

---

## 11. 文档修订记录

| 版本 | 日期 | 说明 |
|------|------|------|
| 1.0 | 2026-05-18 | 初稿：branch 命名、表结构、API 要点与迁移顺序 |
| 1.1 | 2026-05-18 | 网点管理；网点独立账号；JWT + `users.branch_id`；`my-branch` API；Vue 菜单与路由守卫 |
