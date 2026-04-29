package com.milktea.web.dto;

import java.math.BigDecimal;

public record OrderItemDto(
        Long id,
        Long productId,
        String productNameSnapshot,
        BigDecimal unitPriceSnapshot,
        int quantity,
        BigDecimal lineTotal,
        String optionsSnapshot
) {
}
