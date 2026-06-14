package com.milktea.schedule;

import com.milktea.service.rank.BranchSalesRankOrderSnapshot;
import com.milktea.service.rank.BranchSalesRankRedisWriter;
import com.milktea.service.rank.BranchSalesRankSideEffectService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class RankPayReconcileScheduler {

    private static final Logger log = LoggerFactory.getLogger(RankPayReconcileScheduler.class);
    private static final int BATCH_LIMIT = 200;

    private final BranchSalesRankSideEffectService sideEffectService;
    private final BranchSalesRankRedisWriter writer;

    public RankPayReconcileScheduler(
            BranchSalesRankSideEffectService sideEffectService,
            BranchSalesRankRedisWriter writer
    ) {
        this.sideEffectService = sideEffectService;
        this.writer = writer;
    }

    @Scheduled(fixedDelayString = "${milktea.report.redis.pay-reconcile-interval-ms:60000}")
    public void reconcile() {
        List<BranchSalesRankOrderSnapshot> paid = sideEffectService.findSnapshotsNeedingPaidRankWrite(BATCH_LIMIT);
        for (BranchSalesRankOrderSnapshot snapshot : paid) {
            try {
                writer.applyPaidOrder(snapshot);
            } catch (Exception ex) {
                log.warn("Rank pay reconcile failed: orderId={}", snapshot.orderId(), ex);
            }
        }

        List<BranchSalesRankOrderSnapshot> cancelled =
                sideEffectService.findSnapshotsNeedingCancelledRankWrite(BATCH_LIMIT);
        for (BranchSalesRankOrderSnapshot snapshot : cancelled) {
            try {
                writer.applyCancelledAfterPay(snapshot);
            } catch (Exception ex) {
                log.warn("Rank cancel reconcile failed: orderId={}", snapshot.orderId(), ex);
            }
        }

        if (!paid.isEmpty() || !cancelled.isEmpty()) {
            log.info("Rank pay reconcile: paid={}, cancelled={}", paid.size(), cancelled.size());
        }
    }
}
