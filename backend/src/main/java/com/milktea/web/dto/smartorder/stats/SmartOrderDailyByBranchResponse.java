package com.milktea.web.dto.smartorder.stats;

import java.time.LocalDate;
import java.util.List;

public record SmartOrderDailyByBranchResponse(
        LocalDate date,
        long totalCalls,
        List<SmartOrderBranchStatItemDto> items
) {}
