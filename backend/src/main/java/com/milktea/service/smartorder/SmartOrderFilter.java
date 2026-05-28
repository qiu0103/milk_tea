package com.milktea.service.smartorder;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 按解析意图对候选商品硬过滤，并在结果不足时逐步放宽条件（需求规格 §5.3）。
 */
@Component
public class SmartOrderFilter {

    private static final int TOP_N = 3;

    public List<CatalogItem> apply(List<CatalogItem> all, ParsedIntent intent) {
        return filterWithFlags(all, intent, true, true, true);
    }

    /** 放宽：去掉价位与风味条件后重试。 */
    public List<CatalogItem> relax(List<CatalogItem> all, ParsedIntent intent) {
        List<CatalogItem> step1 = filterWithFlags(all, intent, true, true, false);
        if (step1.size() >= TOP_N) {
            return step1;
        }
        List<CatalogItem> step2 = filterWithFlags(all, intent, true, false, false);
        if (step2.size() >= TOP_N) {
            return step2;
        }
        List<CatalogItem> step3 = filterWithFlags(all, intent, false, false, false);
        if (!step3.isEmpty()) {
            return step3;
        }
        return sortByPrice(all).stream().limit(TOP_N).toList();
    }

    private List<CatalogItem> filterWithFlags(
            List<CatalogItem> all,
            ParsedIntent intent,
            boolean useCategoryTemp,
            boolean useFlavor,
            boolean usePrice) {
        List<CatalogItem> filtered = new ArrayList<>();
        List<BigDecimal> prices = all.stream().map(CatalogItem::price).sorted().toList();
        BigDecimal p33 = percentile(prices, 0.33);
        BigDecimal p66 = percentile(prices, 0.66);

        for (CatalogItem item : all) {
            if (!excludeCategories(item, intent)) {
                continue;
            }
            if (useCategoryTemp && !matchCategories(item, intent)) {
                continue;
            }
            if (useCategoryTemp && !matchTemperatures(item, intent)) {
                continue;
            }
            if (useFlavor && !matchFlavors(item, intent)) {
                continue;
            }
            if (usePrice && !matchPrice(item, intent, p33, p66)) {
                continue;
            }
            filtered.add(item);
        }
        return filtered;
    }

    private boolean excludeCategories(CatalogItem item, ParsedIntent intent) {
        if (intent.excludeCategories().isEmpty()) {
            return true;
        }
        Set<String> tags = Set.copyOf(item.tagCodes());
        for (String ex : intent.excludeCategories()) {
            if (tags.contains(ex)) {
                return false;
            }
        }
        return true;
    }

    private boolean matchCategories(CatalogItem item, ParsedIntent intent) {
        if (intent.categories().isEmpty()) {
            return true;
        }
        Set<String> tags = Set.copyOf(item.tagCodes());
        return intent.categories().stream().anyMatch(tags::contains);
    }

    private boolean matchTemperatures(CatalogItem item, ParsedIntent intent) {
        if (intent.temperatures().isEmpty()) {
            return true;
        }
        Set<String> tags = Set.copyOf(item.tagCodes());
        return intent.temperatures().stream().anyMatch(tags::contains);
    }

    private boolean matchFlavors(CatalogItem item, ParsedIntent intent) {
        if (intent.flavors().isEmpty()) {
            return true;
        }
        Set<String> tags = Set.copyOf(item.tagCodes());
        return intent.flavors().stream().anyMatch(tags::contains);
    }

    private boolean matchPrice(CatalogItem item, ParsedIntent intent, BigDecimal p33, BigDecimal p66) {
        String pref = intent.pricePreference();
        if (pref == null || "any".equalsIgnoreCase(pref)) {
            return true;
        }
        Set<String> tags = Set.copyOf(item.tagCodes());
        if ("low".equalsIgnoreCase(pref)) {
            return tags.contains("budget") || item.price().compareTo(p33) <= 0;
        }
        if ("high".equalsIgnoreCase(pref)) {
            return tags.contains("premium") || item.price().compareTo(p66) >= 0;
        }
        return true;
    }

    private List<CatalogItem> sortByPrice(List<CatalogItem> items) {
        return items.stream()
                .sorted(Comparator.comparing(CatalogItem::price).thenComparing(CatalogItem::productId))
                .collect(Collectors.toList());
    }

    private BigDecimal percentile(List<BigDecimal> sorted, double ratio) {
        if (sorted.isEmpty()) {
            return BigDecimal.ZERO;
        }
        int idx = (int) Math.floor((sorted.size() - 1) * ratio);
        return sorted.get(Math.max(0, idx));
    }
}
