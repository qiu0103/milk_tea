package com.milktea.web.dto.smartorder;

import com.milktea.service.smartorder.ParsedIntent;

import java.util.List;

public record ParsedIntentDto(
        List<String> categories,
        List<String> temperatures,
        String pricePreference,
        String sugarPreference,
        List<String> flavors,
        List<String> keywords,
        List<String> excludeCategories
) {
    public static ParsedIntentDto from(ParsedIntent intent) {
        return new ParsedIntentDto(
                intent.categories(),
                intent.temperatures(),
                intent.pricePreference(),
                intent.sugarPreference(),
                intent.flavors(),
                intent.keywords(),
                intent.excludeCategories());
    }
}
