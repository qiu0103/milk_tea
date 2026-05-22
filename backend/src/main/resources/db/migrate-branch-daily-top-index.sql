-- 网点销量榜：按 PAID + paid_at 时间窗聚合 branch 订单数（见 ShopOrderRepository.findBranchSalesTopInRange）。
-- 与 spring.sql.init.continue-on-error 配合：重复执行时忽略 Duplicate key name。

CREATE INDEX idx_orders_status_paid_branch ON orders (status, paid_at, branch_id);
