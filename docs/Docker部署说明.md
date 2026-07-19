# Docker 部署说明

用 Docker Compose 一键拉起：**MySQL + Redis + 后端 + Nginx（顾客 H5 :80 / 管理端 :8088）**。

---

## 一、生产环境需要配置哪些数据

复制环境模板后按表填写（**不要把真实 `.env` 提交到 Git**）：

```bash
cp .env.example .env
```

### 1. 必填

| 配置项 | 变量名 | 说明 |
|--------|--------|------|
| MySQL root 密码 | `MYSQL_ROOT_PASSWORD` | 仅容器内管理用，请用强密码 |
| 业务库账号 | `MYSQL_USER` / `MYSQL_PASSWORD` | 后端连接库用；默认用户名 `milktea` |
| JWT 密钥 | `MILKTEA_JWT_SECRET` | **≥ 32 字符**；生产必须自定义。生成：`openssl rand -base64 48` |

### 2. 强烈建议

| 配置项 | 变量名 | 说明 |
|--------|--------|------|
| DeepSeek API Key | `MILKTEA_LLM_API_KEY` | 智能点单；不配则相关能力降级 |
| 是否启用 LLM | `MILKTEA_LLM_ENABLED` | 默认 `true`；无 Key 可设 `false` |
| Redis 地址 | `REDIS_HOST` / `REDIS_PORT` | 自带 Redis 用 `redis`；**云 Redis** 填厂商 host |
| Redis 密码 | `REDIS_PASSWORD` | 云 Redis 必填；自带 Redis 按需 |

**云 Redis 启动命令**（不启 Compose 内 redis 容器）：

```bash
docker compose -f docker-compose.yml -f docker-compose.cloud-redis.yml up -d --build
```

### 3. 可选（有默认值）

| 配置项 | 变量名 | 默认 |
|--------|--------|------|
| Redis 主机/端口 | `REDIS_HOST` / `REDIS_PORT` | `redis` / `6379`（仅 Docker Compose；本机直跑后端默认 `127.0.0.1`） |
| 销量榜读 Redis | `MILKTEA_REPORT_REDIS_ENABLED` | `true` |
| 支付幂等 Redis | `MILKTEA_IDEMPOTENCY_REDIS_ENABLED` | `true` |
| LLM Base URL / Model | `MILKTEA_LLM_BASE_URL` / `MILKTEA_LLM_MODEL` | DeepSeek 官方默认 |
| 雪花 worker-id | `MILKTEA_ORDER_SNOWFLAKE_WORKER_ID` | `0`（多实例时每实例 0～31 互不相同） |
| 前端 API 前缀 | `VITE_API_BASE` | `/api`（同源反代，一般不用改） |
| 对外端口 | `ADMIN_HTTP_PORT` / `CUSTOMER_HTTP_PORT` | `80` / `8088`（`:80` 为顾客 H5，`:8088` 为管理端） |

### 4. 首次上线还要准备的「数据」

| 项 | 怎么做 |
|----|--------|
| 管理员账号 | 后端首次启动建表后，执行 `docs/sql/init_admin_user.sql`（默认 `admin` / `password`，**上线后立刻改密**） |
| 商品 / 网点等业务数据 | 管理端登录后录入；或自行导入 SQL |
| HTTPS 证书 | Compose 默认 HTTP；生产在前置 Nginx/CDN/云负载均衡终止 TLS，再反代到本机 `80`/`8088` |
| 上传文件持久化 | 已用卷 `uploads_data`；换机需备份该卷 |

### 5. 本地开发额外说明

- `MILKTEA_LLM_API_KEY` 已改为只走环境变量；本机跑后端时也需在 IDE/Shell 中设置，否则智能点单降级。
- JWT 本地仍有默认值；生产必须以 `.env` 覆盖。

---

## 二、启动

```bash
# 1. 填写 .env
cp .env.example .env

# 2. 构建并启动
docker compose up -d --build

# 3. 等 backend healthy 后初始化管理员（PowerShell 示例）
Get-Content docs/sql/init_admin_user.sql | docker compose exec -T mysql mysql -uroot -p"$env:MYSQL_ROOT_PASSWORD" milk_tea
```

Linux/macOS：

```bash
docker compose exec -T mysql mysql -uroot -p"$MYSQL_ROOT_PASSWORD" milk_tea < docs/sql/init_admin_user.sql
```

### 访问入口

| 服务 | 地址 |
|------|------|
| 顾客 H5 | `http://服务器IP/`（默认端口 80） |
| 管理端 | `http://服务器IP:8088/` |
| API（经 Nginx） | `http://服务器IP/api/...` |
| 后端健康检查（容器内） | `http://backend:8080/actuator/health` |

常用命令：

```bash
docker compose ps
docker compose logs -f backend
docker compose down          # 停服务（保留数据卷）
docker compose down -v       # 停服务并删除 MySQL/Redis/上传数据（慎用）
```

---

## 三、结构说明

```text
浏览器
  ├─ :80   → web(Nginx) → H5 静态
  ├─ :8088 → web(Nginx) → admin 静态
  └─ /api、/uploads → backend:8080
后端 → mysql:3306、redis:6379
上传文件 → 卷 uploads_data → /data/uploads
演示商品图 → 镜像内 /opt/milktea/seed-uploads → 首次启动拷入卷（不覆盖已有文件）
```

相关文件：

- `docker-compose.yml` — 编排
- `.env.example` — 环境变量模板
- `backend/Dockerfile` + `backend/docker-entrypoint.sh` — 后端镜像（含演示图灌入）
- `deploy/nginx/Dockerfile` + `default.conf` — 前端构建与反代

---

## 四、生产检查清单

- [ ] `.env` 已填强密码与独立 `MILKTEA_JWT_SECRET`
- [ ] `MILKTEA_LLM_API_KEY` 已配置（若启用智能点单）
- [ ] 已执行管理员 SQL，并修改默认密码
- [ ] 前置 HTTPS；勿把 MySQL/Redis 端口暴露到公网（当前 Compose 未映射它们）
- [ ] 已规划 `uploads_data` / `mysql_data` 备份
- [ ] 多实例时配置不同 `MILKTEA_ORDER_SNOWFLAKE_WORKER_ID`

---

**文档结束**
