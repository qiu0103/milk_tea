package com.milktea.domain;

/**
 * 用户券获取来源，与 {@link CouponIssueChannel} 赠送渠道对应。
 */
public enum UserCouponObtainSource {
    /** 积分商城兑换 */
    REDEEM,
    /** 新人弹窗赠送 */
    NEW_USER_GIFT,
    /** 回流弹窗赠送 */
    RETURN_USER_GIFT,
    /** 生日赠送 */
    BIRTHDAY_GIFT
}
