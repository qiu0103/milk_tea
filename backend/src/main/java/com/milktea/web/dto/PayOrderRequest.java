package com.milktea.web.dto;

/** 支付请求体；无 body 的旧客户端视为不使用优惠券。 */
public record PayOrderRequest(Long userCouponId) {
}
