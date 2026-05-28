package com.milktea.web.dto.smartorder;

import com.milktea.web.dto.RecommendationDto;

import java.util.List;

public record SmartRecommendResponse(
        String query,
        ParsedIntentDto parsedIntent,
        boolean degraded,
        String message,
        List<RecommendationDto> recommendations
) {
    public SmartRecommendResponse {
        recommendations = recommendations == null ? List.of() : recommendations;
    }

    public static SmartRecommendResponse empty(String query, String message) {
        return new SmartRecommendResponse(query, ParsedIntentDto.from(com.milktea.service.smartorder.ParsedIntent.empty()), false, message, List.of());
    }
}
