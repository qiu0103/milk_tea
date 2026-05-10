package com.milktea.web.dto;

import java.util.List;

public record OrderImportResultDto(
        int successCount,
        int failCount,
        List<OrderImportErrorDto> errors,
        String completedAt
) {
}
