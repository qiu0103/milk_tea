package com.milktea.web.dto;

/** 切换优惠券时的预览请求；userCouponId 为 null 表示不使用优惠券。 */
public record OrderCouponPreviewRequest(Long userCouponId) {
}
