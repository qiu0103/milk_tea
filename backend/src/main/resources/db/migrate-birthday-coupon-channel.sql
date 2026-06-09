-- 修正「生日特权券」发放渠道：历史数据可能误设为 POINTS_MALL + 0 积分，导致积分商城兑换报「兑换所需积分无效」
UPDATE coupon
SET issue_channel = 'BIRTHDAY_GIFT',
    points_required = 0,
    status = 'ON_SHELF'
WHERE title = '生日特权券'
  AND (issue_channel <> 'BIRTHDAY_GIFT' OR points_required <> 0 OR status <> 'ON_SHELF');
