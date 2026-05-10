-- 订单批量导入用测试顾客（在 users 表已存在后执行一次）
-- 与 fixtures/order-import-30000.csv 默认用户名一致，避免「用户不存在：bulk_import_demo」
-- 登录用户名: bulk_import_demo  密码: password（与管理员演示哈希相同，仅本地使用）
INSERT INTO users (username, password_hash, role, created_at)
VALUES (
  'bulk_import_demo',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'CUSTOMER',
  CURRENT_TIMESTAMP(6)
)
ON DUPLICATE KEY UPDATE username = username;
