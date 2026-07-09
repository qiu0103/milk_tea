package com.milktea.service.smartorder;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;

@Component
@ConditionalOnMissingBean(RedisSmartOrderStatsRecorder.class)
public class NoOpSmartOrderStatsRecorder implements SmartOrderStatsRecorder {

    @Override
    public void incrementDailyBranchCall(Long branchId) {
        // no-op
    }

    @Override
    public Map<Long, Long> getDailyCountsByBranch(LocalDate date) {
        return Map.of();
    }
}
