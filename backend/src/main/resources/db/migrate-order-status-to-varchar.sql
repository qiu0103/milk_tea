-- 旧库若将 status 建为 ENUM，无法写入 CANCELLED；改为 VARCHAR，与 OrderStatusConverter 持久化一致。
-- 在 Hibernate ddl-auto 执行之后运行（见 application.yml defer-datasource-initialization）。
ALTER TABLE orders MODIFY COLUMN status VARCHAR(32) NOT NULL;
-- 历史数据：曾用 COMPLETED 表示已支付，现统一为 PAID。
UPDATE orders SET status = 'PAID' WHERE UPPER(TRIM(status)) = 'COMPLETED';
-- 历史数据：曾用 PENDING 表示待支付，现统一为 PENDING_PAYMENT。
UPDATE orders SET status = 'PENDING_PAYMENT' WHERE UPPER(TRIM(status)) = 'PENDING';
