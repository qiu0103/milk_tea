package com.milktea.service.smartorder;

import com.milktea.service.ProductTagService;
import com.milktea.web.dto.RecommendationDto;
import com.milktea.web.dto.SuggestedOptionDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 降级模式：关键词 + 标签打分排序，取 Top3，不返回 LLM 建议规格。
 */
@Component
public class SmartOrderFallbackRanker {

    private static final int TOP_N = 3;

    private final ProductTagService productTagService;
    private final SmartOrderOptionMapper optionMapper;

    public SmartOrderFallbackRanker(ProductTagService productTagService, SmartOrderOptionMapper optionMapper) {
        this.productTagService = productTagService;
        this.optionMapper = optionMapper;
    }

    public List<RecommendationDto> rank(List<CatalogItem> catalog, ParsedIntent intent, String query) {
        List<Scored> scored = new ArrayList<>();
        for (CatalogItem item : catalog) {
            scored.add(new Scored(item, score(item, intent, query)));
        }
        scored.sort(
                Comparator.comparingInt(Scored::score)
                        .reversed()
                        .thenComparing(s -> s.item().price())
                        .thenComparing(s -> s.item().productId()));

        List<RecommendationDto> out = new ArrayList<>();
        int rank = 1;
        for (Scored s : scored) {
            if (out.size() >= TOP_N) {
                break;
            }
            String reason = buildReason(s.item(), intent);
            List<SuggestedOptionDto> options = optionMapper.map(s.item(), intent);
            out.add(
                    new RecommendationDto(
                            rank++,
                            s.item().productId(),
                            s.item().name(),
                            s.item().price(),
                            s.item().imageUrl(),
                            reason,
                            null,
                            options));
        }
        return out;
    }

    private int score(CatalogItem item, ParsedIntent intent, String query) {
        int s = 0;
        Set<String> tags = new HashSet<>(item.tagCodes());
        for (String c : intent.categories()) {
            if (tags.contains(c)) {
                s += 3;
            }
        }
        for (String t : intent.temperatures()) {
            if (tags.contains(t)) {
                s += 2;
            }
        }
        if (matchesPriceTier(tags, intent.pricePreference())) {
            s += 2;
        }
        String q = query == null ? "" : query;
        if (!q.isBlank() && item.name() != null && item.name().contains(extractKeyword(q))) {
            s += 1;
        }
        if (item.description() != null && !q.isBlank() && item.description().contains(q)) {
            s += 1;
        }
        return s;
    }

    private boolean matchesPriceTier(Set<String> tags, String pricePreference) {
        if (pricePreference == null || "any".equalsIgnoreCase(pricePreference)) {
            return false;
        }
        if ("low".equalsIgnoreCase(pricePreference)) {
            return tags.contains("budget");
        }
        if ("high".equalsIgnoreCase(pricePreference)) {
            return tags.contains("premium");
        }
        return tags.contains("standard");
    }

    private String extractKeyword(String query) {
        if (query.length() <= 4) {
            return query;
        }
        return query.substring(0, Math.min(4, query.length()));
    }

    private String buildReason(CatalogItem item, ParsedIntent intent) {
        List<String> names = new ArrayList<>();
        var allTags = productTagService.listAll();
        Set<String> codes = new HashSet<>(item.tagCodes());
        for (var t : allTags) {
            if (codes.contains(t.code())
                    && (intent.categories().contains(t.code()) || intent.temperatures().contains(t.code()))) {
                names.add(t.name());
            }
        }
        if (names.isEmpty() && !item.tagCodes().isEmpty()) {
            for (var t : allTags) {
                if (codes.contains(t.code())) {
                    names.add(t.name());
                    if (names.size() >= 3) {
                        break;
                    }
                }
            }
        }
        if (names.isEmpty()) {
            return "根据您的描述为您匹配：" + item.name();
        }
        return "根据您的描述匹配：" + String.join("、", names);
    }

    private record Scored(CatalogItem item, int score) {}
}
