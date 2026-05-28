package com.milktea.service.smartorder;

import com.milktea.web.dto.SuggestedOptionDto;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 按用户甜度/温度偏好，在商品规格组中选取优先选项（需求规格 §5.4）。
 */
@Component
public class SmartOrderOptionMapper {

    public List<SuggestedOptionDto> map(CatalogItem item, ParsedIntent intent) {
        List<SuggestedOptionDto> out = new ArrayList<>();
        if (item.optionGroups() == null) {
            return out;
        }
        for (OptionGroupSummary group : item.optionGroups()) {
            String gn = group.groupName() == null ? "" : group.groupName();
            if (isSugarGroup(gn) && !"any".equalsIgnoreCase(intent.sugarPreference())) {
                pickByPriority(group, sugarPriority(intent.sugarPreference())).ifPresent(out::add);
            } else if (isIceGroup(gn)) {
                if (!intent.temperatures().isEmpty()) {
                    pickByPriority(group, icePriority(intent.temperatures())).ifPresent(out::add);
                }
            }
        }
        return out;
    }

    private boolean isSugarGroup(String name) {
        return name.contains("甜") || name.contains("糖");
    }

    private boolean isIceGroup(String name) {
        return name.contains("冰") || name.contains("温度");
    }

    private List<String> sugarPriority(String pref) {
        return switch (pref.toLowerCase(Locale.ROOT)) {
            case "none" -> List.of("无糖", "零糖", "三分糖");
            case "less" -> List.of("三分糖", "半糖", "微糖");
            case "normal" -> List.of("正常糖", "标准糖");
            case "more" -> List.of("全糖", "正常糖");
            default -> List.of();
        };
    }

    private List<String> icePriority(List<String> temperatures) {
        if (temperatures.contains("iced")) {
            return List.of("少冰", "正常冰", "去冰");
        }
        if (temperatures.contains("hot")) {
            return List.of("热", "温");
        }
        if (temperatures.contains("room")) {
            return List.of("常温");
        }
        return List.of();
    }

    private java.util.Optional<SuggestedOptionDto> pickByPriority(
            OptionGroupSummary group, List<String> labels) {
        for (String label : labels) {
            for (OptionValueSummary v : group.values()) {
                if (v.label() != null && v.label().contains(label)) {
                    return java.util.Optional.of(
                            new SuggestedOptionDto(group.groupName(), v.valueId(), v.label()));
                }
            }
        }
        return java.util.Optional.empty();
    }
}
