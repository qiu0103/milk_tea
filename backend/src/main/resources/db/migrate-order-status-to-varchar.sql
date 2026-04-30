-- 旧库若将 status 建为 ENUM，无法写入 CANCELLED；改为 VARCHAR 与 JPA @Enumerated(STRING) 一致。
-- 在 Hibernate ddl-auto 执行之后运行（见 application.yml defer-datasource-initialization）。
ALTER TABLE orders MODIFY COLUMN status VARCHAR(32) NOT NULL;
