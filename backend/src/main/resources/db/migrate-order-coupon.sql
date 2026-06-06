-- 订单优惠券结算：orders 表新增券与金额快照列（与 Hibernate ddl-auto:update 互补，用于历史数据回填）
-- 执行前请确认列是否已由 JPA 自动创建；若列已存在且非空约束已满足，可仅执行 UPDATE 段。

UPDATE orders
SET subtotal_amount = total_amount,
    coupon_discount_amount = 0,
    payable_amount = total_amount
WHERE subtotal_amount IS NULL;
