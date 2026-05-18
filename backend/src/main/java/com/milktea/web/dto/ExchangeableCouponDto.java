package com.milktea.web.dto;

import java.math.BigDecimal;

public record ExchangeableCouponDto(
        long id,
        String title,
        BigDecimal deductAmount,
        int pointsRequired,
        /** yyyy-MM-dd */
        String validUntil,
        String listedAt
) {
}
