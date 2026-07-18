package com.milktea.service.smartorder;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Map;

/**
 * 销量榜 Redis 关闭时的兜底（与 {@link RedisSmartOrderStatsRecorder} 互斥）。
 */
@Component
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "false")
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
