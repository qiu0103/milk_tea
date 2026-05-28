package com.milktea.service.smartorder;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmartOrderFilterTest {

    private final SmartOrderFilter filter = new SmartOrderFilter();

    @Test
    void apply_filtersByCategory() {
        CatalogItem fruit =
                item(1L, "柠檬茶", List.of("fruit_tea", "iced", "budget"), "12.00");
        CatalogItem milk = item(2L, "珍珠奶茶", List.of("milk_tea", "iced"), "18.00");
        ParsedIntent intent = new ParsedIntent(List.of("fruit_tea"), List.of(), "any", "any", List.of(), List.of(), List.of());

        List<CatalogItem> result = filter.apply(List.of(fruit, milk), intent);

        assertTrue(result.stream().anyMatch(c -> c.productId().equals(1L)));
        assertFalse(result.stream().anyMatch(c -> c.productId().equals(2L)));
    }

    @Test
    void relax_returnsItemsWhenStrictFilterEmpty() {
        CatalogItem onlyMilk = item(1L, "奶茶", List.of("milk_tea"), "15.00");
        ParsedIntent intent =
                new ParsedIntent(List.of("fruit_tea"), List.of("iced"), "low", "any", List.of(), List.of(), List.of());

        List<CatalogItem> relaxed = filter.relax(List.of(onlyMilk), intent);

        assertFalse(relaxed.isEmpty());
    }

    private static CatalogItem item(Long id, String name, List<String> tags, String price) {
        return new CatalogItem(id, name, new BigDecimal(price), "", tags, List.of(), "");
    }
}
