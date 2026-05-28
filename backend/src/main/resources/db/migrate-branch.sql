-- 分店（branch）增量数据迁移：在 Hibernate ddl-auto 已对实体建表之后执行。
-- 可与 spring.sql.init.continue-on-error 配合容错重复执行。
-- MySQL / MariaDB。

UPDATE users SET role = 'ADMIN_HQ' WHERE role = 'ADMIN';

INSERT INTO branches (id, name, code, status, sort_order, created_at, updated_at, deleted)
SELECT 1, '默认分店', 'DEFAULT', 'OPEN', 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6), 0 FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM branches b WHERE b.id = 1);

-- 含 NULL 与指向已删除/不存在的 branch 的脏数据，避免 Hibernate 加 FK 前约束失败（与 defer-datasource-initialization 顺序无关时亦可清理）
UPDATE orders o
LEFT JOIN branches b ON b.id = o.branch_id
SET o.branch_id = 1
WHERE b.id IS NULL;

UPDATE cart_items c
LEFT JOIN branches b ON b.id = c.branch_id
SET c.branch_id = 1
WHERE b.id IS NULL;

INSERT INTO branch_products (branch_id, product_id, inventory, daily_inventory, sellable_status, created_at, updated_at)
SELECT b.id AS branch_id,
       p.id,
       p.inventory,
       p.daily_inventory,
       'ONLINE',
       CURRENT_TIMESTAMP(6),
       CURRENT_TIMESTAMP(6)
FROM branches b
CROSS JOIN products p
WHERE b.deleted = 0
  AND p.is_deleted = 0
  AND NOT EXISTS (SELECT 1 FROM branch_products bp WHERE bp.branch_id = b.id AND bp.product_id = p.id);
