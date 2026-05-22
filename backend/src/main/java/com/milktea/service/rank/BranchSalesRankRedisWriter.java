package com.milktea.service.rank;

import com.milktea.config.BranchSalesRankProperties;
import com.milktea.domain.ReportPeriod;
import com.milktea.domain.ShopOrder;
import com.milktea.repository.ShopOrderRepository;
import com.milktea.service.ReportPeriodBounds;
import org.hibernate.Hibernate;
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

    private final BranchSalesRankProperties properties;
    private final StringRedisTemplate redis;
    private final ShopOrderRepository shopOrderRepository;

    public BranchSalesRankRedisWriter(
            BranchSalesRankProperties properties,
            StringRedisTemplate redis,
            ShopOrderRepository shopOrderRepository
    ) {
        this.properties = properties;
        this.redis = redis;
        this.shopOrderRepository = shopOrderRepository;
    }

    @Transactional(readOnly = true)
    public void applyPaidOrder(Long orderId) {
        shopOrderRepository.findById(orderId).ifPresent(this::applyPaidOrder);
    }

    public void applyPaidOrder(ShopOrder order) {
        if (!properties.isEnabled()) {
            return;
        }
        try {
            doApplyPaidOrder(order);
        } catch (Exception ex) {
            log.warn("Redis rank write failed for paid order {}: {}", order.getId(), ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public void applyCancelledAfterPay(Long orderId) {
        shopOrderRepository.findById(orderId).ifPresent(this::applyCancelledAfterPay);
    }

    public void applyCancelledAfterPay(ShopOrder order) {
        if (!properties.isEnabled()) {
            return;
        }
        try {
            doApplyCancelledAfterPay(order);
        } catch (Exception ex) {
            log.warn("Redis rank write failed for cancelled order {}: {}", order.getId(), ex.getMessage());
        }
    }

    private void doApplyPaidOrder(ShopOrder order) {
        if (order.getPaidAt() == null || order.getBranch() == null) {
            return;
        }
        Hibernate.initialize(order.getBranch());
        if (order.getBranch().isDeleted()) {
            return;
        }
        String evtKey = eventKey(order.getId(), "PAID");
        if (!acquireEventIdempotency(evtKey)) {
            return;
        }
        applyDelta(order.getPaidAt(), order.getBranch().getId(), order.getTotalAmount(), 1);
    }

    private void doApplyCancelledAfterPay(ShopOrder order) {
        if (order.getPaidAt() == null || order.getBranch() == null) {
            return;
        }
        Hibernate.initialize(order.getBranch());
        if (order.getBranch().isDeleted()) {
            return;
        }
        String evtKey = eventKey(order.getId(), "CANCELLED");
        if (!acquireEventIdempotency(evtKey)) {
            return;
        }
        applyDelta(order.getPaidAt(), order.getBranch().getId(), order.getTotalAmount(), -1);
    }

    private void applyDelta(Instant paidAt, long branchId, BigDecimal totalAmount, int countDelta) {
        LocalDate paidDate = paidAt.atZone(ReportPeriodBounds.SHANGHAI).toLocalDate();
        long centsDelta = toCents(totalAmount) * countDelta;
        String branchKey = Long.toString(branchId);

        for (ReportPeriod period : ReportPeriod.values()) {
            LocalDate anchor = ReportPeriodBounds.periodAnchor(period, paidDate);
            String rankKey = rankKey(period, anchor);
            String amtKey = amountKey(period, anchor);

            redis.opsForZSet().incrementScore(rankKey, branchKey, countDelta);
            if (centsDelta != 0) {
                redis.opsForHash().increment(amtKey, branchKey, centsDelta);
            }
            refreshTtl(period, rankKey, amtKey);
        }
    }

    private boolean acquireEventIdempotency(String evtKey) {
        Boolean acquired = redis.opsForValue().setIfAbsent(evtKey, "1", EVENT_TTL);
        return Boolean.TRUE.equals(acquired);
    }

    private void refreshTtl(ReportPeriod period, String rankKey, String amtKey) {
        Duration ttl = ttlFor(period);
        redis.expire(rankKey, ttl);
        redis.expire(amtKey, ttl);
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

    private String eventKey(Long orderId, String event) {
        return properties.getKeyPrefix() + "evt:" + orderId + ":" + event;
    }

    static long toCents(BigDecimal amount) {
        if (amount == null) {
            return 0L;
        }
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValue();
    }
}
