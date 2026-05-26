package com.milktea.service.rank;

import com.milktea.config.BranchSalesRankProperties;
import com.milktea.domain.ReportPeriod;
import com.milktea.service.ReportPeriodBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@Component
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class BranchSalesRankReconcileJob {

    private static final Logger log = LoggerFactory.getLogger(BranchSalesRankReconcileJob.class);

    private final BranchSalesRankProperties properties;
    private final BranchSalesRankRebuilder rebuilder;

    /** 创建 BranchSalesRankReconcileJob 实例。 */
    public BranchSalesRankReconcileJob(
            BranchSalesRankProperties properties,
            BranchSalesRankRebuilder rebuilder
    ) {
        this.properties = properties;
        this.rebuilder = rebuilder;
    }

    @Scheduled(
            cron = "${milktea.report.redis.reconcile-cron:0 30 2 * * *}",
            zone = "${milktea.report.redis.reconcile-zone:Asia/Shanghai}"
    )
    /** 处理门店销量排行reconcile任务的 reconcileCurrentPeriods 逻辑。 */
    public void reconcileCurrentPeriods() {
        if (!properties.isEnabled()) {
            return;
        }
        LocalDate today = LocalDate.now(ReportPeriodBounds.SHANGHAI);
        for (ReportPeriod period : ReportPeriod.values()) {
            reconcilePeriod(period, today);
        }
    }

    /** 处理门店销量排行reconcile任务的 reconcilePeriod 逻辑。 */
    public void reconcilePeriod(ReportPeriod period, LocalDate anchorDate) {
        Map<Long, BranchSalesRankRebuilder.Aggregate> mysql = rebuilder.loadMysqlAggregates(period, anchorDate);
        Map<Long, BranchSalesRankRebuilder.Aggregate> redis = rebuilder.loadRedisAggregates(period, anchorDate);

        Set<Long> branchIds = new HashSet<>();
        branchIds.addAll(mysql.keySet());
        branchIds.addAll(redis.keySet());

        boolean mismatch = false;
        for (Long branchId : branchIds) {
            BranchSalesRankRebuilder.Aggregate m = mysql.getOrDefault(branchId, new BranchSalesRankRebuilder.Aggregate(0, 0));
            BranchSalesRankRebuilder.Aggregate r = redis.getOrDefault(branchId, new BranchSalesRankRebuilder.Aggregate(0, 0));
            if (m.orderCount() != r.orderCount() || m.cents() != r.cents()) {
                mismatch = true;
                break;
            }
        }

        if (mismatch) {
            log.warn("Branch sales rank mismatch detected for period {}, rebuilding", period);
            rebuilder.rebuild(period, anchorDate);
        }
    }
}
