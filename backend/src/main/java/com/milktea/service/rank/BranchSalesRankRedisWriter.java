package com.milktea.service.rank;

import com.milktea.config.BranchSalesRankProperties;
import com.milktea.domain.ReportPeriod;
import com.milktea.repository.ShopOrderRepository;
import com.milktea.service.ReportPeriodBounds;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

@Service
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class BranchSalesRankRedisWriter {

    private static final Logger log = LoggerFactory.getLogger(BranchSalesRankRedisWriter.class);
    private static final Duration EVENT_TTL = Duration.ofDays(7);
    private static final long[] RETRY_BACKOFF_MS = {50L, 100L};

    private final BranchSalesRankProperties properties;
    private final StringRedisTemplate redis;
    private final ShopOrderRepository shopOrderRepository;
    private final BranchSalesRankLuaScripts luaScripts;

    public BranchSalesRankRedisWriter(
            BranchSalesRankProperties properties,
            StringRedisTemplate redis,
            ShopOrderRepository shopOrderRepository,
            BranchSalesRankLuaScripts luaScripts
    ) {
        this.properties = properties;
        this.redis = redis;
        this.shopOrderRepository = shopOrderRepository;
        this.luaScripts = luaScripts;
    }

    @Transactional(readOnly = true)
    public void applyPaidOrder(Long orderId) {
        shopOrderRepository.findById(orderId)
                .map(BranchSalesRankOrderSnapshot::from)
                .ifPresent(this::applyPaidOrder);
    }

    public void applyPaidOrder(BranchSalesRankOrderSnapshot snapshot) {
        if (!properties.isEnabled()) {
            return;
        }
        try {
            doApplyPaidOrder(snapshot);
        } catch (Exception ex) {
            log.warn("Redis rank write failed for paid order {}: {}", snapshot.orderId(), ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public void applyCancelledAfterPay(Long orderId) {
        shopOrderRepository.findById(orderId)
                .map(BranchSalesRankOrderSnapshot::from)
                .ifPresent(this::applyCancelledAfterPay);
    }

    public void applyCancelledAfterPay(BranchSalesRankOrderSnapshot snapshot) {
        if (!properties.isEnabled()) {
            return;
        }
        try {
            doApplyCancelledAfterPay(snapshot);
        } catch (Exception ex) {
            log.warn("Redis rank write failed for cancelled order {}: {}", snapshot.orderId(), ex.getMessage());
        }
    }

    private void doApplyPaidOrder(BranchSalesRankOrderSnapshot snapshot) {
        if (snapshot.paidAt() == null || snapshot.branchDeleted()) {
            return;
        }
        applyDelta(snapshot.orderId(), "PAID", snapshot.paidAt(), snapshot.branchId(), snapshot.totalAmount(), 1);
    }

    private void doApplyCancelledAfterPay(BranchSalesRankOrderSnapshot snapshot) {
        if (snapshot.paidAt() == null || snapshot.branchDeleted()) {
            return;
        }
        applyDelta(snapshot.orderId(), "CANCELLED", snapshot.paidAt(), snapshot.branchId(), snapshot.totalAmount(), -1);
    }

    private void applyDelta(
            long orderId,
            String event,
            Instant paidAt,
            long branchId,
            BigDecimal totalAmount,
            int countDelta
    ) {
        LocalDate paidDate = paidAt.atZone(ReportPeriodBounds.SHANGHAI).toLocalDate();
        long centsDelta = toCents(totalAmount) * countDelta;
        String branchKey = Long.toString(branchId);
        String evtKey = eventKey(orderId, event);

        LocalDate dayAnchor = ReportPeriodBounds.periodAnchor(ReportPeriod.DAY, paidDate);
        LocalDate weekAnchor = ReportPeriodBounds.periodAnchor(ReportPeriod.WEEK, paidDate);
        LocalDate monthAnchor = ReportPeriodBounds.periodAnchor(ReportPeriod.MONTH, paidDate);

        String rankKeyDay = rankKey(ReportPeriod.DAY, dayAnchor);
        String amtKeyDay = amountKey(ReportPeriod.DAY, dayAnchor);
        String rankKeyWeek = rankKey(ReportPeriod.WEEK, weekAnchor);
        String amtKeyWeek = amountKey(ReportPeriod.WEEK, weekAnchor);
        String rankKeyMonth = rankKey(ReportPeriod.MONTH, monthAnchor);
        String amtKeyMonth = amountKey(ReportPeriod.MONTH, monthAnchor);

        long evtTtlSeconds = EVENT_TTL.toSeconds();
        long ttlDaySeconds = ttlFor(ReportPeriod.DAY).toSeconds();
        long ttlWeekSeconds = ttlFor(ReportPeriod.WEEK).toSeconds();
        long ttlMonthSeconds = ttlFor(ReportPeriod.MONTH).toSeconds();

        executeLuaWithRetry(
                evtKey,
                evtTtlSeconds,
                branchKey,
                countDelta,
                centsDelta,
                rankKeyDay,
                amtKeyDay,
                rankKeyWeek,
                amtKeyWeek,
                rankKeyMonth,
                amtKeyMonth,
                ttlDaySeconds,
                ttlWeekSeconds,
                ttlMonthSeconds
        );
    }

    private void executeLuaWithRetry(
            String evtKey,
            long evtTtlSeconds,
            String branchKey,
            int countDelta,
            long centsDelta,
            String rankKeyDay,
            String amtKeyDay,
            String rankKeyWeek,
            String amtKeyWeek,
            String rankKeyMonth,
            String amtKeyMonth,
            long ttlDaySeconds,
            long ttlWeekSeconds,
            long ttlMonthSeconds
    ) {
        int maxRetries = Math.max(0, properties.getLuaRetryMax());
        Exception lastFailure = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                luaScripts.applyDelta(
                        redis,
                        evtKey,
                        evtTtlSeconds,
                        branchKey,
                        countDelta,
                        centsDelta,
                        rankKeyDay,
                        amtKeyDay,
                        rankKeyWeek,
                        amtKeyWeek,
                        rankKeyMonth,
                        amtKeyMonth,
                        ttlDaySeconds,
                        ttlWeekSeconds,
                        ttlMonthSeconds
                );
                return;
            } catch (Exception ex) {
                lastFailure = ex;
                if (attempt < maxRetries) {
                    sleepQuietly(RETRY_BACKOFF_MS[Math.min(attempt, RETRY_BACKOFF_MS.length - 1)]);
                }
            }
        }
        if (lastFailure != null) {
            throw new IllegalStateException("Lua rank apply failed after retries", lastFailure);
        }
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Lua rank apply retry interrupted", ex);
        }
    }

    String eventKey(long orderId, String event) {
        return properties.getKeyPrefix() + "evt:" + orderId + ":" + event;
    }

    private Duration ttlFor(ReportPeriod period) {
        BranchSalesRankProperties.TtlDays ttl = properties.getTtlDays();
        int days = switch (period) {
            case DAY -> ttl.getDay();
            case WEEK -> ttl.getWeek();
            case MONTH -> ttl.getMonth();
        };
        return Duration.ofDays(days);
    }

    private String rankKey(ReportPeriod period, LocalDate anchor) {
        return properties.getKeyPrefix() + period.name() + ":" + ReportPeriodBounds.formatAnchor(anchor);
    }

    private String amountKey(ReportPeriod period, LocalDate anchor) {
        return rankKey(period, anchor) + ":amt";
    }

    static long toCents(BigDecimal amount) {
        if (amount == null) {
            return 0L;
        }
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValue();
    }
}
