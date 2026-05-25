-- 验证码登录：users 表增加 phone，password_hash 允许 NULL
ALTER TABLE users ADD COLUMN phone VARCHAR(11) NULL COMMENT '登录手机号';
CREATE UNIQUE INDEX uk_users_phone ON users(phone);
ALTER TABLE users MODIFY password_hash VARCHAR(128) NULL COMMENT 'BCrypt；验证码注册用户可为空';
