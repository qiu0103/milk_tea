package com.milktea.service.smartorder;

import java.time.LocalDate;
import java.util.Map;

public interface SmartOrderStatsRecorder {

    void incrementDailyBranchCall(Long branchId);

    Map<Long, Long> getDailyCountsByBranch(LocalDate date);
}
