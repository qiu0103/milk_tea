package com.milktea.service;

import com.milktea.domain.Branch;
import com.milktea.repository.BranchRepository;
import com.milktea.service.smartorder.SmartOrderStatsRecorder;
import com.milktea.web.dto.smartorder.stats.SmartOrderBranchStatItemDto;
import com.milktea.web.dto.smartorder.stats.SmartOrderDailyByBranchResponse;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
public class SmartOrderStatsService {

    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    private final BranchRepository branchRepository;
    private final SmartOrderStatsRecorder statsRecorder;

    public SmartOrderStatsService(BranchRepository branchRepository, SmartOrderStatsRecorder statsRecorder) {
        this.branchRepository = branchRepository;
        this.statsRecorder = statsRecorder;
    }

    public SmartOrderDailyByBranchResponse getDailyByBranch(LocalDate date) {
        LocalDate today = LocalDate.now(SHANGHAI);
        if (date.isAfter(today)) {
            throw ApiException.badRequest("不能查询未来日期");
        }

        List<Branch> branches = branchRepository.findByDeletedFalseOrderBySortOrderAscIdAsc();
        Map<Long, Long> counts = statsRecorder.getDailyCountsByBranch(date);

        List<SmartOrderBranchStatItemDto> items = new ArrayList<>();
        long total = 0;
        for (Branch branch : branches) {
            long callCount = counts.getOrDefault(branch.getId(), 0L);
            total += callCount;
            items.add(new SmartOrderBranchStatItemDto(0, branch.getId(), branch.getName(), callCount));
        }

        items.sort(Comparator
                .comparingLong(SmartOrderBranchStatItemDto::callCount).reversed()
                .thenComparingLong(SmartOrderBranchStatItemDto::branchId));

        List<SmartOrderBranchStatItemDto> ranked = new ArrayList<>();
        int rank = 1;
        for (SmartOrderBranchStatItemDto item : items) {
            ranked.add(item.withRank(rank++));
        }

        return new SmartOrderDailyByBranchResponse(date, total, ranked);
    }
}
