-- 蜜雪冰城风格测试商品（20 种），幂等：按名称跳过已存在记录。
-- 需在 migrate-branch.sql 之后执行，以便同步默认分店可售库存。

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '冰鲜柠檬水', 4.00, '鲜切柠檬片搭配纯净水，清爽解腻，蜜雪招牌。', '', 'ON_SHELF', 200, 200, 90, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '冰鲜柠檬水' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '珍珠奶茶', 6.00, '经典红茶底配 Q 弹珍珠，香甜顺滑。', '', 'ON_SHELF', 200, 200, 120, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '珍珠奶茶' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '黑糖珍珠奶茶', 7.00, '黑糖挂壁，焦香浓郁，珍珠软糯有嚼劲。', '', 'ON_SHELF', 200, 200, 120, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '黑糖珍珠奶茶' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '三拼霸霸奶茶', 8.00, '珍珠、布丁、椰果三拼，料足量大。', '', 'ON_SHELF', 200, 200, 150, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '三拼霸霸奶茶' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '厚芋泥芋圆奶', 9.00, '绵密芋泥搭配软糯芋圆，奶香十足。', '', 'ON_SHELF', 200, 200, 150, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '厚芋泥芋圆奶' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '四季春茶', 4.00, '原叶四季春，清香回甘，轻负担纯茶。', '', 'ON_SHELF', 200, 200, 60, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '四季春茶' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '芝士奶盖四季春', 9.00, '咸香芝士奶盖配四季春茶，层次丰富。', '', 'ON_SHELF', 200, 200, 120, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '芝士奶盖四季春' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '棒打鲜橙', 6.00, '整颗鲜橙现捣，果香浓郁，维 C 满满。', '', 'ON_SHELF', 200, 200, 120, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '棒打鲜橙' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '满杯百香果', 7.00, '百香果酸爽，夏日解渴首选。', '', 'ON_SHELF', 200, 200, 120, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '满杯百香果' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '杨枝甘露', 8.00, '芒果、西柚、椰奶经典搭配，港式风味。', '', 'ON_SHELF', 200, 200, 150, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '杨枝甘露' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '草莓啵啵', 8.00, '草莓果酱配脆啵啵，酸甜可口。', '', 'ON_SHELF', 200, 200, 120, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '草莓啵啵' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '桃桃摇摇奶昔', 7.00, '水蜜桃风味奶昔，摇匀后口感更佳。', '', 'ON_SHELF', 200, 200, 120, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '桃桃摇摇奶昔' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '草莓摇摇奶昔', 7.00, '草莓果酱奶昔，冰沙质感，少女最爱。', '', 'ON_SHELF', 200, 200, 120, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '草莓摇摇奶昔' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '雪顶咖啡', 6.00, '美式咖啡配轻盈雪顶，苦甜平衡。', '', 'ON_SHELF', 200, 200, 90, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '雪顶咖啡' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '奥利奥雪顶咖啡', 7.00, '奥利奥碎配雪顶咖啡，层次丰富。', '', 'ON_SHELF', 200, 200, 90, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '奥利奥雪顶咖啡' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '椰椰拿铁', 9.00, '生椰配浓缩咖啡，丝滑顺口。', '', 'ON_SHELF', 200, 200, 90, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '椰椰拿铁' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '葡萄冰美式', 7.00, '葡萄果香中和美式苦感，清爽提神。', '', 'ON_SHELF', 200, 200, 90, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '葡萄冰美式' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '芒果大圣代', 6.00, '芒果酱淋面圣代，冰雪王国招牌甜品。', '', 'ON_SHELF', 200, 200, 60, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '芒果大圣代' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '草莓大圣代', 6.00, '草莓果酱圣代，酸甜冰爽。', '', 'ON_SHELF', 200, 200, 60, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '草莓大圣代' AND p.is_deleted = 0);

INSERT INTO products (name, price, description, image_url, shelf_status, inventory, daily_inventory, prep_seconds, is_deleted, created_at, updated_at)
SELECT '摩天脆脆', 2.00, '经典脆筒冰淇淋，性价比之王。', '', 'ON_SHELF', 200, 200, 45, 0, CURRENT_TIMESTAMP(6), CURRENT_TIMESTAMP(6) FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM products p WHERE p.name = '摩天脆脆' AND p.is_deleted = 0);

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
  AND p.name IN (
    '冰鲜柠檬水', '珍珠奶茶', '黑糖珍珠奶茶', '三拼霸霸奶茶', '厚芋泥芋圆奶',
    '四季春茶', '芝士奶盖四季春', '棒打鲜橙', '满杯百香果', '杨枝甘露',
    '草莓啵啵', '桃桃摇摇奶昔', '草莓摇摇奶昔', '雪顶咖啡', '奥利奥雪顶咖啡',
    '椰椰拿铁', '葡萄冰美式', '芒果大圣代', '草莓大圣代', '摩天脆脆'
  )
  AND NOT EXISTS (SELECT 1 FROM branch_products bp WHERE bp.branch_id = b.id AND bp.product_id = p.id);
