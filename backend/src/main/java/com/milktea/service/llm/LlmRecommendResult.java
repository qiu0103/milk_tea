package com.milktea.service.llm;

import com.milktea.service.smartorder.ParsedIntent;

import java.util.List;

/** LLM 返回的意图与推荐列表（尚未做白名单校验）。 */
public record LlmRecommendResult(
        ParsedIntent parsedIntent,
        List<LlmRecommendation> recommendations
) {
}
