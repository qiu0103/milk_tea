ALTER TABLE products
    ADD COLUMN prep_seconds INT NOT NULL DEFAULT 180 COMMENT '单杯制作时长(秒)';

ALTER TABLE orders
    ADD COLUMN prep_seconds_total INT NULL COMMENT '支付时本单制作秒数快照',
    ADD COLUMN estimated_pickup_at DATETIME(3) NULL COMMENT '预估取餐时刻',
    ADD COLUMN picked_up_at DATETIME(3) NULL COMMENT '确认已取餐时刻';

-- 历史已支付订单视为已取餐（非制作中）
UPDATE orders
SET status = 'PICKED_UP',
    picked_up_at = COALESCE(picked_up_at, paid_at, updated_at, created_at)
WHERE status = 'PAID';

-- 若曾误标为 PREPARING 且无取餐预估快照，一并纠正为已取餐
UPDATE orders
SET status = 'PICKED_UP',
    picked_up_at = COALESCE(picked_up_at, paid_at, updated_at, created_at)
WHERE status = 'PREPARING'
  AND prep_seconds_total IS NULL
  AND estimated_pickup_at IS NULL;

CREATE INDEX idx_orders_branch_status_paid
    ON orders (branch_id, status, paid_at);
