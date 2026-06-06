-- user_coupon 可用券查询与核销：按 user_id + status 过滤
-- 与 spring.sql.init.continue-on-error 配合：重复执行时忽略 Duplicate key name。

CREATE INDEX idx_user_coupon_user_status ON user_coupon (user_id, status);
CREATE INDEX idx_user_coupon_used_order ON user_coupon (used_order_id);
