package com.milktea.web.dto;

import com.milktea.domain.ReportPeriod;

import java.time.LocalDate;
import java.util.List;

public record DailyBranchTopLiveResponse(
        ReportPeriod period,
        LocalDate date,
        LocalDate periodStart,
        LocalDate periodEnd,
        List<DailyBranchTopItemDto> items,
        String source
) {}
