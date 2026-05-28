package com.milktea.web.dto;

import com.milktea.domain.ProductShelfStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record AdminProductRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull @DecimalMin("0.01") BigDecimal price,
        @Size(max = 2048) String description,
        @Size(max = 1024) String imageUrl,
        @NotNull ProductShelfStatus shelfStatus,
        @NotNull @Min(0) Integer inventory,
        @NotNull @Min(0) Integer dailyInventory,
        @NotNull @Min(1) @Max(3600) Integer prepSeconds,
        @Valid List<AdminOptionGroupRequest> optionGroups,
        /** 智能点单标签 ID 列表，可为空。 */
        List<Long> tagIds
) {
    public AdminProductRequest {
        optionGroups = optionGroups == null ? List.of() : optionGroups;
        tagIds = tagIds == null ? List.of() : tagIds;
    }
}
