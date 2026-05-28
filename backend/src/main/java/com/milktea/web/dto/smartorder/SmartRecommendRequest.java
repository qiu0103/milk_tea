package com.milktea.web.dto.smartorder;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SmartRecommendRequest(
        @NotNull Long branchId,
        @NotBlank @Size(min = 1, max = 500) String query
) {
}
