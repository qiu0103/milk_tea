package com.milktea.web.dto;

import com.milktea.domain.BranchSellable;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BranchProductPatchRequest(
        @NotNull @Min(0) Integer inventory,
        @NotNull @Min(0) Integer dailyInventory,
        @NotNull BranchSellable sellableStatus
) {}
