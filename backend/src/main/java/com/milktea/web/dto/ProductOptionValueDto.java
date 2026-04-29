package com.milktea.web.dto;

public record ProductOptionValueDto(
        Long id,
        String label,
        int sortOrder
) {
}
