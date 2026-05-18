-- 将 legacy users.points 迁入 user_point（幂等：已有 user_point 的用户跳过）。
-- 需在 Hibernate/JPA 已创建 user_point 表之后执行（spring.jpa.defer-datasource-initialization: true）。
INSERT INTO user_point (user_id, total_points, updated_at)
SELECT u.id, u.points, CURRENT_TIMESTAMP(6)
FROM users u
WHERE NOT EXISTS (SELECT 1 FROM user_point p WHERE p.user_id = u.id);
