package com.milktea.web.dto;

import java.math.BigDecimal;

public record ProductDetailDto(
        Long id,
        String name,
        BigDecimal price,
        String imageUrl,
        String description,
        String shelfStatus,
        boolean deleted,
        String createdAt,
        String updatedAt
) {
}
