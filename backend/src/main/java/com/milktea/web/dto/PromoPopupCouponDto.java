package com.milktea.web.dto;

import java.math.BigDecimal;

public record PromoPopupCouponDto(
        long id,
        String title,
        BigDecimal deductAmount,
        String validUntil
) {
}
