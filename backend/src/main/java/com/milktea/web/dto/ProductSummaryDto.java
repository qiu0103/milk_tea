package com.milktea.web.dto;

import java.math.BigDecimal;

public record ProductSummaryDto(
        Long id,
        String name,
        BigDecimal price,
        String imageUrl,
        String shelfStatus,
        int inventory,
        Integer lowStockThreshold
) {
}
