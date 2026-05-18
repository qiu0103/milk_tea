-- 管理员种子数据（请在表由 JPA 创建后执行一次）
-- 登录用户名: admin  密码: password  （首登后请更换并在生产环境使用强密码）
-- password 的 BCrypt(10) 哈希（与 Spring/Laravel 常用测试向量一致）
INSERT INTO users (username, password_hash, role, created_at)
VALUES (
  'admin',
  '$2a$10$92IXUNpkjO0rOQ5byMi.Ye4oKoEa3Ro9llC/.og/at2.uheWG/igi',
  'ADMIN_HQ',
  CURRENT_TIMESTAMP(6)
)
ON DUPLICATE KEY UPDATE username = username;
