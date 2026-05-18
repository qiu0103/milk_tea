package com.milktea.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record AddCartItemRequest(
        @NotNull Long branchId,
        @NotNull Long productId,
        @NotNull @Min(1) @Max(99) Integer quantity,
        List<Long> selectedOptionValueIds
) {
    public AddCartItemRequest {
        selectedOptionValueIds = selectedOptionValueIds == null ? List.of() : selectedOptionValueIds;
    }
}
