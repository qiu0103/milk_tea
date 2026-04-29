package com.milktea.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AdminOptionGroupRequest(
        @NotBlank @Size(max = 100) String name,
        @Min(0) int sortOrder,
        @NotNull @Valid @Size(min = 1) List<AdminOptionValueRequest> values
) {
}
