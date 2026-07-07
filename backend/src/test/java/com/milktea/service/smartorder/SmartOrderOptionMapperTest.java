package com.milktea.service.smartorder;

import com.milktea.web.dto.SuggestedOptionDto;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SmartOrderOptionMapperTest {

    private final SmartOrderOptionMapper mapper = new SmartOrderOptionMapper();

    @Test
    void mapsLessSugarToPreferredLabel() {
        CatalogItem item =
                new CatalogItem(
                        1L,
                        "绿茶",
                        new BigDecimal("12"),
                        "",
                        List.of(),
                        List.of(
                                new OptionGroupSummary(
                                        "甜度",
                                        List.of(
                                                new OptionValueSummary(10L, "全糖"),
                                                new OptionValueSummary(11L, "三分糖"),
                                                new OptionValueSummary(12L, "半糖")))),
                        "");
        ParsedIntent intent =
                new ParsedIntent(List.of(), List.of(), "any", "less", List.of(), List.of(), List.of());

        List<SuggestedOptionDto> options = mapper.map(item, intent);

        assertEquals(1, options.size());
        assertEquals(11L, options.get(0).valueId());
        assertTrue(options.get(0).label().contains("三分糖"));
    }

    @Test
    void fillsDefaultForNonSugarIceGroups() {
        CatalogItem item =
                new CatalogItem(
                        1L,
                        "果茶",
                        new BigDecimal("15"),
                        "",
                        List.of(),
                        List.of(
                                new OptionGroupSummary(
                                        "甜度",
                                        List.of(
                                                new OptionValueSummary(10L, "全糖"),
                                                new OptionValueSummary(11L, "三分糖"))),
                                new OptionGroupSummary(
                                        "加料",
                                        List.of(
                                                new OptionValueSummary(20L, "不加料"),
                                                new OptionValueSummary(21L, "椰果")))),
                        "");
        ParsedIntent intent =
                new ParsedIntent(List.of(), List.of(), "any", "any", List.of(), List.of(), List.of());

        List<SuggestedOptionDto> options = mapper.map(item, intent);

        assertEquals(2, options.size());
        assertEquals(10L, options.get(0).valueId());
        assertEquals(20L, options.get(1).valueId());
    }
}
