package com.milktea.web.dto;

import com.milktea.domain.ProductShelfStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AdminProductRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        @Size(max = 2048) String description,
        @Size(max = 1024) String imageUrl,
        @NotNull ProductShelfStatus shelfStatus
) {
}
