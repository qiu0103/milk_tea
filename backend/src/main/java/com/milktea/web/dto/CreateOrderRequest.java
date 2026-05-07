package com.milktea.web.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CreateOrderRequest(
        @NotNull Long productId,
        @NotNull @Min(1) @Max(99) Integer quantity,
        List<Long> selectedOptionValueIds
) {
    public CreateOrderRequest {
        selectedOptionValueIds = selectedOptionValueIds == null ? List.of() : selectedOptionValueIds;
    }
}
