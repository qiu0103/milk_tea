package com.milktea.service.smartorder;

import java.util.List;

/**
 * 从用户自然语言解析出的结构化点单偏好（与需求规格 §5.2 对齐）。
 */
public record ParsedIntent(
        List<String> categories,
        List<String> temperatures,
        String pricePreference,
        String sugarPreference,
        List<String> flavors,
        List<String> keywords,
        List<String> excludeCategories
) {
    public ParsedIntent {
        categories = categories == null ? List.of() : categories;
        temperatures = temperatures == null ? List.of() : temperatures;
        flavors = flavors == null ? List.of() : flavors;
        keywords = keywords == null ? List.of() : keywords;
        excludeCategories = excludeCategories == null ? List.of() : excludeCategories;
        if (pricePreference == null || pricePreference.isBlank()) {
            pricePreference = "any";
        }
        if (sugarPreference == null || sugarPreference.isBlank()) {
            sugarPreference = "any";
        }
    }

    public static ParsedIntent empty() {
        return new ParsedIntent(List.of(), List.of(), "any", "any", List.of(), List.of(), List.of());
    }
}
