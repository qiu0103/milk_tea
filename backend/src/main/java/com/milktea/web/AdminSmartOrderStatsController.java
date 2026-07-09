package com.milktea.web;

import com.milktea.service.SmartOrderStatsService;
import com.milktea.web.dto.smartorder.stats.SmartOrderDailyByBranchResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/admin/smart-order/stats")
@PreAuthorize("hasRole('ADMIN_HQ')")
public class AdminSmartOrderStatsController {

    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    private final SmartOrderStatsService statsService;

    public AdminSmartOrderStatsController(SmartOrderStatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/daily-by-branch")
    public SmartOrderDailyByBranchResponse dailyByBranch(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        LocalDate queryDate = date != null ? date : LocalDate.now(SHANGHAI);
        return statsService.getDailyByBranch(queryDate);
    }
}
