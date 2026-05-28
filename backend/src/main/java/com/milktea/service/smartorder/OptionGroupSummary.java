package com.milktea.service.smartorder;

import java.util.List;

public record OptionGroupSummary(String groupName, List<OptionValueSummary> values) {
}
