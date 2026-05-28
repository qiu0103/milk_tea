package com.milktea.service.smartorder;

import java.math.BigDecimal;
import java.util.List;

/**
 * 分店可售商品摘要，供 LLM 上下文与规则过滤使用（不含图片 URL 以省 token）。
 */
public record CatalogItem(
        Long productId,
        String name,
        BigDecimal price,
        String description,
        List<String> tagCodes,
        List<OptionGroupSummary> optionGroups,
        String imageUrl
) {
}
