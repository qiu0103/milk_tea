package com.milktea.web.dto;

import java.math.BigDecimal;

public record PromoClaimResponse(
        long userCouponId,
        String title,
        BigDecimal deductAmount,
        String validUntil,
        String message
) {
}
