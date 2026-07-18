package com.milktea.web.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record AdminOptionGroupRequest(
        /** 已有规格栏 ID；新建时为 null。保存时按 ID 更新，避免 orphan 重建导致购物车选项 ID 失效。 */
        Long id,
        @NotBlank @Size(max = 100) String name,
        @Min(0) int sortOrder,
        @NotNull @Valid @Size(min = 1) List<AdminOptionValueRequest> values
) {
}
