package com.milktea.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProductDetailDto(
        Long id,
        String name,
        BigDecimal price,
        String imageUrl,
        String description,
        String shelfStatus,
        boolean deleted,
        String createdAt,
        String updatedAt,
        int inventory,
        int dailyInventory,
        int prepSeconds,
        /** 顾客端接口下发低库存阈值；管理端可为 null。 */
        Integer lowStockThreshold,
        List<ProductOptionGroupDto> optionGroups,
        /** 管理端商品详情展示已选标签；顾客端接口为 null。 */
        List<ProductTagDefinitionDto> tags
) {
}
