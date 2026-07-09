-- 蜜雪冰城风格测试商品（20 种），幂等：按名称跳过已存在记录。
-- 需在 migrate-branch.sql 之后执行，以便同步默认分店可售库存。
--
-- 商品种子已迁移至 MixueTestProductSeedService（启动时 ApplicationRunner 写入，UTF-8 安全）。
-- 请勿再从此 SQL 插入商品，否则在 Windows 默认 GBK 环境下易出现名称乱码并与 Java 种子重复。

