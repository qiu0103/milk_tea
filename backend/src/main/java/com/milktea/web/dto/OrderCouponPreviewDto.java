package com.milktea.web.dto;

import java.math.BigDecimal;

/** 优惠券预览结果（不写库）。 */
public record OrderCouponPreviewDto(
        BigDecimal subtotalAmount,
        BigDecimal couponDiscount,
        BigDecimal payableAmount,
        Long selectedUserCouponId,
        String selectedCouponTitle
) {
}
