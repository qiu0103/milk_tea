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

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class BranchSalesRankRebuilder {

    private static final Logger log = LoggerFactory.getLogger(BranchSalesRankRebuilder.class);

    private final BranchSalesRankProperties properties;
    private final StringRedisTemplate redis;
    private final ShopOrderRepository shopOrderRepository;

    /** 创建 BranchSalesRankRebuilder 实例。 */
    public BranchSalesRankRebuilder(
            BranchSalesRankProperties properties,
            StringRedisTemplate redis,
            ShopOrderRepository shopOrderRepository
    ) {
        this.properties = properties;
        this.redis = redis;
        this.shopOrderRepository = shopOrderRepository;
    }

    /** 重建currentall。 */
    public void rebuildCurrentAll() {
        if (!properties.isEnabled()) {
            return;
        }
        LocalDate today = LocalDate.now(ReportPeriodBounds.SHANGHAI);
        for (ReportPeriod period : ReportPeriod.values()) {
            rebuild(period, today);
        }
    }

    /** 重建门店销量排行rebuilder。 */
    public void rebuild(ReportPeriod period, LocalDate anchorDate) {
        if (!properties.isEnabled()) {
            return;
        }
        ReportPeriodBounds.Bounds bounds = ReportPeriodBounds.resolve(period, anchorDate);
        LocalDate anchor = bounds.periodStart();
        /** 处理门店销量排行rebuilder的 rankKey 逻辑。 */
        String rankKey = rankKey(period, anchor);
        /** 处理门店销量排行rebuilder的 amountKey 逻辑。 */
        String amtKey = amountKey(period, anchor);

        List<Object[]> rows = shopOrderRepository.findBranchSalesAggregatesInRange(bounds.start(), bounds.end());
        redis.delete(rankKey);
        redis.delete(amtKey);

        for (Object[] row : rows) {
            long branchId = ((Number) row[0]).longValue();
            long orderCount = ((Number) row[1]).longValue();
            long cents = BranchSalesRankRedisWriter.toCents(toBigDecimal(row[2]));
            if (orderCount <= 0) {
                continue;
            }
            String branchKey = Long.toString(branchId);
            redis.opsForZSet().add(rankKey, branchKey, orderCount);
            if (cents != 0) {
                redis.opsForHash().put(amtKey, branchKey, Long.toString(cents));
            }
        }

        /** 处理门店销量排行rebuilder的 ttlFor 逻辑。 */
        Duration ttl = ttlFor(period);
        redis.expire(rankKey, ttl);
        redis.expire(amtKey, ttl);
        log.info("Rebuilt branch sales rank for {} anchor {}", period, ReportPeriodBounds.formatAnchor(anchor));
    }

    /** 加载mysqlaggregates。 */
    public Map<Long, Aggregate> loadMysqlAggregates(ReportPeriod period, LocalDate anchorDate) {
        ReportPeriodBounds.Bounds bounds = ReportPeriodBounds.resolve(period, anchorDate);
        List<Object[]> rows = shopOrderRepository.findBranchSalesAggregatesInRange(bounds.start(), bounds.end());
        Map<Long, Aggregate> map = new HashMap<>();
        for (Object[] row : rows) {
            long branchId = ((Number) row[0]).longValue();
            long orderCount = ((Number) row[1]).longValue();
            long cents = BranchSalesRankRedisWriter.toCents(toBigDecimal(row[2]));
            map.put(branchId, new Aggregate(orderCount, cents));
        }
        return map;
    }

    /** 加载Redisaggregates。 */
    public Map<Long, Aggregate> loadRedisAggregates(ReportPeriod period, LocalDate anchorDate) {
        if (!properties.isEnabled()) {
            return Map.of();
        }
        ReportPeriodBounds.Bounds bounds = ReportPeriodBounds.resolve(period, anchorDate);
        LocalDate anchor = bounds.periodStart();
        /** 处理门店销量排行rebuilder的 rankKey 逻辑。 */
        String rankKey = rankKey(period, anchor);
        /** 处理门店销量排行rebuilder的 amountKey 逻辑。 */
        String amtKey = amountKey(period, anchor);

        Map<Long, Aggregate> map = new HashMap<>();
        var tuples = redis.opsForZSet().rangeWithScores(rankKey, 0, -1);
        if (tuples == null) {
            return map;
        }
        for (var tuple : tuples) {
            if (tuple.getValue() == null || tuple.getScore() == null) {
                continue;
            }
            long branchId = Long.parseLong(tuple.getValue());
            long orderCount = tuple.getScore().longValue();
            if (orderCount <= 0) {
                continue;
            }
            Object amtRaw = redis.opsForHash().get(amtKey, tuple.getValue());
            long cents = amtRaw != null ? Long.parseLong(amtRaw.toString()) : 0L;
            map.put(branchId, new Aggregate(orderCount, cents));
        }
        return map;
    }

    /** 处理门店销量排行rebuilder的 ttlFor 逻辑。 */
    private Duration ttlFor(ReportPeriod period) {
        BranchSalesRankProperties.TtlDays ttl = properties.getTtlDays();
        int days = switch (period) {
            case DAY -> ttl.getDay();
            case WEEK -> ttl.getWeek();
            case MONTH -> ttl.getMonth();
        };
        return Duration.ofDays(days);
    }

    /** 处理门店销量排行rebuilder的 rankKey 逻辑。 */
    private String rankKey(ReportPeriod period, LocalDate anchor) {
        return properties.getKeyPrefix() + period.name() + ":" + ReportPeriodBounds.formatAnchor(anchor);
    }

    /** 处理门店销量排行rebuilder的 amountKey 逻辑。 */
    private String amountKey(ReportPeriod period, LocalDate anchor) {
        /** 处理门店销量排行rebuilder的 rankKey 逻辑。 */
        return rankKey(period, anchor) + ":amt";
    }

    /** 转换为bigdecimal。 */
    private static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        if (value instanceof Number n) {
            return BigDecimal.valueOf(n.doubleValue());
        }
        /** 处理门店销量排行rebuilder的 BigDecimal 逻辑。 */
        return new BigDecimal(value.toString());
    }

    public record Aggregate(long orderCount, long cents) {}
}
