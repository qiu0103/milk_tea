package com.milktea.web.dto;

import com.milktea.domain.BranchStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BranchUpdateRequest(
        @NotBlank String name,
        String code,
        String address,
        String phone,
        @NotNull BranchStatus status,
        @NotNull @Min(0) Integer sortOrder
) {}
