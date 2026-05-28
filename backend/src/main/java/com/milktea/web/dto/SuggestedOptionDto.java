package com.milktea.web.dto;

/** 智能推荐建议的规格选项（对应购物车 selectedOptionValueIds）。 */
public record SuggestedOptionDto(String groupName, Long valueId, String label) {
}
