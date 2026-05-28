package com.milktea.service.smartorder;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 无 LLM 时从用户输入提取简单关键词意图（降级模式）。
 */
@Component
public class FallbackIntentParser {

    public ParsedIntent parse(String query) {
        String q = query == null ? "" : query.toLowerCase(Locale.ROOT);
        List<String> categories = new ArrayList<>();
        List<String> temperatures = new ArrayList<>();
        List<String> keywords = new ArrayList<>();
        String pricePreference = "any";
        String sugarPreference = "any";

        if (containsAny(q, "果茶", "水果茶")) {
            categories.add("fruit_tea");
        }
        if (containsAny(q, "奶茶")) {
            categories.add("milk_tea");
        }
        if (containsAny(q, "纯茶", "清茶")) {
            categories.add("pure_tea");
        }
        if (containsAny(q, "冰", "冷")) {
            temperatures.add("iced");
        }
        if (containsAny(q, "热饮", "热", "温")) {
            temperatures.add("hot");
        }
        if (containsAny(q, "便宜", "实惠", "低价", "经济")) {
            pricePreference = "low";
        }
        if (containsAny(q, "少糖", "三分糖", "微糖")) {
            sugarPreference = "less";
        }
        if (containsAny(q, "无糖", "零糖")) {
            sugarPreference = "none";
        }

        return new ParsedIntent(categories, temperatures, pricePreference, sugarPreference, List.of(), keywords, List.of());
    }

    private boolean containsAny(String q, String... words) {
        for (String w : words) {
            if (q.contains(w)) {
                return true;
            }
        }
        return false;
    }
}
