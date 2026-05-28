package com.milktea.web.dto;

/**
 * 商品标签字典项，管理端展示与商品打标使用。
 */
public record ProductTagDefinitionDto(
        Long id,
        String code,
        String name,
        String category,
        int sortOrder
) {
}
