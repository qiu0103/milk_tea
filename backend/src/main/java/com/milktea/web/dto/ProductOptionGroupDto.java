package com.milktea.web.dto;

import java.util.List;

public record ProductOptionGroupDto(
        Long id,
        String name,
        int sortOrder,
        List<ProductOptionValueDto> values
) {
}
