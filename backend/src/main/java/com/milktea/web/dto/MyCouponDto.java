package com.milktea.web.dto;

import java.math.BigDecimal;

public record MyCouponDto(
        long id,
        String title,
        BigDecimal deductAmount,
        String validUntil,
        String displayStatus,
        String obtainedAt,
        Long usedOrderId
) {
}
