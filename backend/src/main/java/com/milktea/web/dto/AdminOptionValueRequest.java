package com.milktea.web.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminOptionValueRequest(
        /** 已有选项 ID；新建时为 null。 */
        Long id,
        @NotBlank @Size(max = 100) String label,
        @Min(0) int sortOrder
) {
}
