-- 顾客消费积分余额；与 User.points 及《消费积分》需求一致。
-- Hibernate ddl-auto 可能已建列；重复执行时若报列已存在可忽略（spring.sql.init.continue-on-error: true）。
ALTER TABLE users ADD COLUMN points INT NOT NULL DEFAULT 0 COMMENT '消费积分余额';
