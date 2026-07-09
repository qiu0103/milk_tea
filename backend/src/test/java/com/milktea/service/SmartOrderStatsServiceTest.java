package com.milktea.service;

import com.milktea.domain.Branch;
import com.milktea.domain.BranchStatus;
import com.milktea.repository.BranchRepository;
import com.milktea.service.smartorder.SmartOrderStatsRecorder;
import com.milktea.web.dto.smartorder.stats.SmartOrderBranchStatItemDto;
import com.milktea.web.dto.smartorder.stats.SmartOrderDailyByBranchResponse;
import com.milktea.web.error.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SmartOrderStatsServiceTest {

    @Mock
    private BranchRepository branchRepository;
    @Mock
    private SmartOrderStatsRecorder statsRecorder;

    private SmartOrderStatsService service;

    @BeforeEach
    void setUp() {
        service = new SmartOrderStatsService(branchRepository, statsRecorder);
    }

    @Test
    void getDailyByBranch_sortsByCallCountDescThenBranchIdAsc() {
        Branch b1 = branch(1L, "中山路店");
        Branch b2 = branch(2L, "大学城店");
        Branch b3 = branch(3L, "万达广场店");
        when(branchRepository.findByDeletedFalseOrderBySortOrderAscIdAsc())
                .thenReturn(List.of(b1, b2, b3));
        when(statsRecorder.getDailyCountsByBranch(any())).thenReturn(Map.of(
                1L, 38L,
                3L, 45L
        ));

        SmartOrderDailyByBranchResponse response = service.getDailyByBranch(LocalDate.of(2026, 7, 7));

        assertThat(response.totalCalls()).isEqualTo(83L);
        assertThat(response.items()).extracting(SmartOrderBranchStatItemDto::rank)
                .containsExactly(1, 2, 3);
        assertThat(response.items()).extracting(SmartOrderBranchStatItemDto::branchId)
                .containsExactly(3L, 1L, 2L);
        assertThat(response.items()).extracting(SmartOrderBranchStatItemDto::callCount)
                .containsExactly(45L, 38L, 0L);
    }

    @Test
    void getDailyByBranch_rejectsFutureDate() {
        LocalDate future = LocalDate.now().plusDays(1);

        assertThatThrownBy(() -> service.getDailyByBranch(future))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("不能查询未来日期");
    }

    private static Branch branch(Long id, String name) {
        Branch branch = new Branch();
        branch.setId(id);
        branch.setName(name);
        branch.setStatus(BranchStatus.OPEN);
        branch.setSortOrder(0);
        branch.setDeleted(false);
        return branch;
    }
}
