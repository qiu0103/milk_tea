package com.milktea.web.dto;

import java.math.BigDecimal;

/** 待支付订单详情中可选的用户优惠券（仅返回当前可用券）。 */
public record OrderCouponOptionDto(
        long id,
        String title,
        BigDecimal deductAmount,
        String validUntil,
        boolean eligible,
        String ineligibleReason
) {
}
