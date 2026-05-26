package com.milktea.web;

import com.milktea.domain.ReportPeriod;
import com.milktea.service.BranchSalesReportService;
import com.milktea.service.rank.BranchSalesRankLiveService;
import com.milktea.service.rank.BranchSalesRankRebuilder;
import com.milktea.service.rank.BranchSalesRankReconcileJob;
import com.milktea.web.dto.DailyBranchTopLiveResponse;
import com.milktea.web.dto.DailyBranchTopResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;

@RestController
@RequestMapping("/api/admin/reports")
@PreAuthorize("hasRole('ADMIN_HQ')")
public class AdminReportController {

    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    private final BranchSalesReportService branchSalesReportService;
    private final BranchSalesRankLiveService branchSalesRankLiveService;
    private final ObjectProvider<BranchSalesRankRebuilder> rankRebuilder;
    private final ObjectProvider<BranchSalesRankReconcileJob> reconcileJob;

    /** 创建 AdminReportController 实例。 */
    public AdminReportController(
            BranchSalesReportService branchSalesReportService,
            BranchSalesRankLiveService branchSalesRankLiveService,
            ObjectProvider<BranchSalesRankRebuilder> rankRebuilder,
            ObjectProvider<BranchSalesRankReconcileJob> reconcileJob
    ) {
        this.branchSalesReportService = branchSalesReportService;
        this.branchSalesRankLiveService = branchSalesRankLiveService;
        this.rankRebuilder = rankRebuilder;
        this.reconcileJob = reconcileJob;
    }

    /** 处理管理端报表的 dailyBranchTop 逻辑。 */
    @GetMapping("/daily-branch-top")
    public DailyBranchTopResponse dailyBranchTop(
            @RequestParam(defaultValue = "DAY") ReportPeriod period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "3") int limit
    ) {
        LocalDate queryDate = date != null ? date : LocalDate.now(SHANGHAI);
        return branchSalesReportService.getBranchTop(period, queryDate, limit);
    }


    /**
     * 网点实时销量榜
     */
    @GetMapping("/daily-branch-top/live")
    public DailyBranchTopLiveResponse liveBranchTop(
            @RequestParam(defaultValue = "DAY") ReportPeriod period,
            @RequestParam(defaultValue = "3") int limit
    ) {
        return branchSalesRankLiveService.getLiveTop(period, limit);
    }

    /** 重建current排行。 */
    @PostMapping("/daily-branch-top/rebuild")
    public ResponseEntity<Void> rebuildCurrentRank() {
        BranchSalesRankRebuilder rebuilder = rankRebuilder.getIfAvailable();
        if (rebuilder == null) {
            return ResponseEntity.noContent().build();
        }
        rebuilder.rebuildCurrentAll();
        return ResponseEntity.noContent().build();
    }

    /** 处理管理端报表的 reconcileCurrentRank 逻辑。 */
    @PostMapping("/daily-branch-top/reconcile")
    public ResponseEntity<Void> reconcileCurrentRank() {
        BranchSalesRankReconcileJob job = reconcileJob.getIfAvailable();
        if (job == null) {
            return ResponseEntity.noContent().build();
        }
        job.reconcileCurrentPeriods();
        return ResponseEntity.noContent().build();
    }
}
