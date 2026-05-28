package com.milktea.service.llm;

import java.util.List;

/** LLM 单条推荐（productId 与 optionValueId 须在后端校验）。 */
public record LlmRecommendation(
        Long productId,
        int rank,
        String reason,
        List<Long> suggestedOptionValueIds
) {
    public LlmRecommendation {
        suggestedOptionValueIds =
                suggestedOptionValueIds == null ? List.of() : suggestedOptionValueIds;
    }
}
