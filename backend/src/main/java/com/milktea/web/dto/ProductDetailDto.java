package com.milktea.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProductDetailDto(
        Long id,
        String name,
        BigDecimal price,
        String imageUrl,
        String description,
        String shelfStatus,
        boolean deleted,
        String createdAt,
        String updatedAt,
        List<ProductOptionGroupDto> optionGroups
) {
}
