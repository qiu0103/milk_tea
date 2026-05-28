package com.milktea.web.dto;

import java.math.BigDecimal;
import java.util.List;

/** 单条智能推荐结果。 */
public record RecommendationDto(
        int rank,
        Long productId,
        String name,
        BigDecimal price,
        String imageUrl,
        String reason,
        Double matchScore,
        List<SuggestedOptionDto> suggestedOptions
) {
    public RecommendationDto {
        suggestedOptions = suggestedOptions == null ? List.of() : suggestedOptions;
    }
}
