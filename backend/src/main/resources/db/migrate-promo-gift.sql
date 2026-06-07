-- 自动赠券弹窗：users.last_login_at、coupon.issue_channel、user_coupon.obtain_source、
-- user_promo_popup_log、user_promo_claim
-- 与 spring.sql.init.continue-on-error 配合：重复执行时忽略已存在列/索引。

ALTER TABLE users
  ADD COLUMN last_login_at DATETIME(3) NULL COMMENT '上次登录时间（赠券回流判定）';

ALTER TABLE coupon
  ADD COLUMN issue_channel VARCHAR(32) NOT NULL DEFAULT 'POINTS_MALL' COMMENT '发放渠道';

UPDATE coupon SET issue_channel = 'POINTS_MALL' WHERE issue_channel IS NULL OR issue_channel = '';

ALTER TABLE user_coupon
  ADD COLUMN obtain_source VARCHAR(32) NOT NULL DEFAULT 'REDEEM' COMMENT '获取来源';

UPDATE user_coupon SET obtain_source = 'REDEEM' WHERE obtain_source IS NULL OR obtain_source = '';

CREATE TABLE IF NOT EXISTS user_promo_popup_log (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  popup_date DATE NOT NULL COMMENT '自然日 Asia/Shanghai',
  campaign VARCHAR(32) NULL COMMENT 'NEW_USER / RETURN_USER',
  action VARCHAR(16) NOT NULL COMMENT 'SHOWN / DISMISSED / CLAIMED',
  return_event_key VARCHAR(64) NULL COMMENT '回流弹窗展示时写入，供领取接口还原事件键',
  created_at DATETIME(3) NOT NULL,
  UNIQUE KEY uk_promo_popup_user_date (user_id, popup_date)
);

CREATE TABLE IF NOT EXISTS user_promo_claim (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  campaign VARCHAR(32) NOT NULL COMMENT 'NEW_USER / RETURN_USER',
  coupon_id BIGINT NOT NULL,
  user_coupon_id BIGINT NOT NULL,
  return_event_key VARCHAR(64) NOT NULL COMMENT '新人: NEW_USER:{userId}；回流: {userId}:{上次登录日期}',
  created_at DATETIME(3) NOT NULL,
  UNIQUE KEY uk_promo_claim_event (return_event_key)
);
