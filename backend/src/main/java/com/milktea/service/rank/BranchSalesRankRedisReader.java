package com.milktea.service.rank;

import com.milktea.config.BranchSalesRankProperties;
import com.milktea.domain.Branch;
import com.milktea.domain.ReportPeriod;
import com.milktea.repository.BranchRepository;
import com.milktea.service.BranchSalesReportService;
import com.milktea.service.ReportPeriodBounds;
import com.milktea.web.dto.DailyBranchTopItemDto;
import com.milktea.web.dto.DailyBranchTopLiveResponse;
import com.milktea.web.error.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class BranchSalesRankRedisReader {

    private static final Logger log = LoggerFactory.getLogger(BranchSalesRankRedisReader.class);

    private final BranchSalesRankProperties properties;
    private final StringRedisTemplate redis;
    private final BranchRepository branchRepository;
    private final BranchSalesReportService branchSalesReportService;

    /** 创建 BranchSalesRankRedisReader 实例。 */
    public BranchSalesRankRedisReader(
            BranchSalesRankProperties properties,
            StringRedisTemplate redis,
            BranchRepository branchRepository,
            BranchSalesReportService branchSalesReportService
    ) {
        this.properties = properties;
        this.redis = redis;
        this.branchRepository = branchRepository;
        this.branchSalesReportService = branchSalesReportService;
    }



    //redis网点实时销量榜
    public DailyBranchTopLiveResponse getLiveTop(ReportPeriod period, int limit) {
        ReportPeriod effectivePeriod = period != null ? period : ReportPeriod.DAY;
        if (limit < 1 || limit > 10) {
            throw ApiException.unprocessable("limit 须在 1 至 10 之间");
        }

        LocalDate today = LocalDate.now(ReportPeriodBounds.SHANGHAI);
        ReportPeriodBounds.Bounds bounds = ReportPeriodBounds.resolve(effectivePeriod, today);

        if (!properties.isEnabled()) {
            throw ApiException.serviceUnavailable("Redis 未启用");
        }

        try {
            /** 读取Redis。 */
            return readFromRedis(effectivePeriod, today, bounds, limit);
        } catch (Exception ex) {
            log.warn("Branch sales live rank: Redis read failed ({}), fallback={}", ex.getMessage(), properties.isFallbackToMysqlOnRead());
            if (properties.isFallbackToMysqlOnRead()) {
                /** 转换为实时响应。 */
                return toLiveResponse(
                        branchSalesReportService.getBranchTop(effectivePeriod, today, limit),
                        "MYSQL_FALLBACK"
                );
            }
            throw ApiException.serviceUnavailable("实时榜暂不可用");
        }
    }


    //从redis中获取实时销量榜数据
    private DailyBranchTopLiveResponse readFromRedis(
            ReportPeriod period,
            LocalDate today,
            ReportPeriodBounds.Bounds bounds,
            int limit
    ) {
        LocalDate anchor = bounds.periodStart();
        /** 处理candidate的 rankKey 逻辑。 */
        String rankKey = rankKey(period, anchor);
        /** 处理candidate的 amountKey 逻辑。 */
        String amtKey = amountKey(period, anchor);

        int candidateCount = Math.max(limit * 3, limit);
        Set<ZSetOperations.TypedTuple<String>> tuples =
                redis.opsForZSet().reverseRangeWithScores(rankKey, 0, candidateCount - 1L);

        List<Candidate> candidates = new ArrayList<>();
        if (tuples != null) {
            List<String> branchIds = new ArrayList<>();
            for (ZSetOperations.TypedTuple<String> tuple : tuples) {
                if (tuple.getValue() != null && !tuple.getValue().isBlank()) {
                    branchIds.add(tuple.getValue());
                }
            }
            List<Object> amounts = branchIds.isEmpty()
                    ? List.of()
                    : redis.opsForHash().multiGet(amtKey, new ArrayList<>(branchIds));

            for (int i = 0; i < branchIds.size(); i++) {
                String branchIdStr = branchIds.get(i);
                long branchId = Long.parseLong(branchIdStr);
                Double score = tuples.stream()
                        .filter(t -> branchIdStr.equals(t.getValue()))
                        .map(ZSetOperations.TypedTuple::getScore)
                        .findFirst()
                        .orElse(0.0);
                long orderCount = score.longValue();
                if (orderCount <= 0) {
                    continue;
                }
                Object amtObj = amounts != null && i < amounts.size() ? amounts.get(i) : null;
                String amtRaw = amtObj != null ? amtObj.toString() : null;
                candidates.add(new Candidate(branchId, orderCount, parseCents(amtRaw)));
            }
        }

        candidates.sort(Comparator
                .comparingLong(Candidate::orderCount).reversed()
                .thenComparingLong(Candidate::branchId));

        Set<Long> branchIdSet = candidates.stream().map(Candidate::branchId).collect(Collectors.toSet());
        Map<Long, Branch> branches = new HashMap<>();
        if (!branchIdSet.isEmpty()) {
            branchRepository.findAllById(branchIdSet).forEach(b -> branches.put(b.getId(), b));
        }

        List<DailyBranchTopItemDto> items = new ArrayList<>();
        for (Candidate c : candidates) {
            Branch branch = branches.get(c.branchId());
            if (branch == null || branch.isDeleted()) {
                continue;
            }
            items.add(new DailyBranchTopItemDto(
                    0,
                    c.branchId(),
                    branch.getName(),
                    c.orderCount(),
                    centsToAmount(c.cents())
            ));
            if (items.size() >= limit) {
                break;
            }
        }

        for (int i = 0; i < items.size(); i++) {
            DailyBranchTopItemDto item = items.get(i);
            items.set(i, new DailyBranchTopItemDto(
                    i + 1,
                    item.branchId(),
                    item.branchName(),
                    item.orderCount(),
                    item.salesAmount()
            ));
        }

        /** 处理candidate的 DailyBranchTopLiveResponse 逻辑。 */
        return new DailyBranchTopLiveResponse(
                period,
                today,
                bounds.periodStart(),
                bounds.periodEnd(),
                items,
                "REDIS"
        );
    }

    /** 转换为实时响应。 */
    private static DailyBranchTopLiveResponse toLiveResponse(
            com.milktea.web.dto.DailyBranchTopResponse mysql,
            String source
    ) {
        /** 处理candidate的 DailyBranchTopLiveResponse 逻辑。 */
        return new DailyBranchTopLiveResponse(
                mysql.period(),
                mysql.date(),
                mysql.periodStart(),
                mysql.periodEnd(),
                mysql.items(),
                source
        );
    }

    /** 处理candidate的 rankKey 逻辑。 */
    private String rankKey(ReportPeriod period, LocalDate anchor) {
        return properties.getKeyPrefix() + period.name() + ":" + ReportPeriodBounds.formatAnchor(anchor);
    }

    /** 处理candidate的 amountKey 逻辑。 */
    private String amountKey(ReportPeriod period, LocalDate anchor) {
        /** 处理candidate的 rankKey 逻辑。 */
        return rankKey(period, anchor) + ":amt";
    }

    /** 解析cents。 */
    private static long parseCents(String raw) {
        if (raw == null || raw.isBlank()) {
            return 0L;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }

    /** 处理candidate的 centsToAmount 逻辑。 */
    private static BigDecimal centsToAmount(long cents) {
        return BigDecimal.valueOf(cents, 2).setScale(2, RoundingMode.HALF_UP);
    }

    private record Candidate(long branchId, long orderCount, long cents) {}
}
