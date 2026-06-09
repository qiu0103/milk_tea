package com.milktea.domain;

/**
 * 优惠券发放渠道：积分商城兑换 / 新人赠送 / 回流赠送 / 生日赠送。
 */
public enum CouponIssueChannel {
    /** 积分商城兑换（历史数据默认值） */
    POINTS_MALL,
    /** 新人登录弹窗赠送 */
    NEW_USER_GIFT,
    /** 回流用户登录弹窗赠送 */
    RETURN_USER_GIFT,
    /** 生日赠送 */
    BIRTHDAY_GIFT
}
