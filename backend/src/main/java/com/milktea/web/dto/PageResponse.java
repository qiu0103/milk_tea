package com.milktea.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record PageResponse<T>(
        List<T> content,
        long totalElements,
        int page,
        int size,
        int totalPages,
        boolean last
) {
}
