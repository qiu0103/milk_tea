package com.milktea.service;

import com.milktea.config.LlmProperties;
import com.milktea.domain.Role;
import com.milktea.security.AuthUser;
import com.milktea.service.llm.LlmClient;
import com.milktea.service.llm.LlmRecommendation;
import com.milktea.service.llm.LlmRecommendResult;
import com.milktea.service.smartorder.CatalogItem;
import com.milktea.service.smartorder.FallbackIntentParser;
import com.milktea.service.smartorder.ParsedIntent;
import com.milktea.service.smartorder.SmartOrderCatalogLoader;
import com.milktea.service.smartorder.SmartOrderFallbackRanker;
import com.milktea.service.smartorder.SmartOrderFilter;
import com.milktea.service.smartorder.SmartOrderMetrics;
import com.milktea.service.smartorder.SmartOrderOptionMapper;
import com.milktea.service.smartorder.SmartOrderOutcomes;
import com.milktea.service.smartorder.SmartOrderRateLimiter;
import com.milktea.service.smartorder.SmartOrderStatsRecorder;
import com.milktea.web.dto.RecommendationDto;
import com.milktea.web.dto.SuggestedOptionDto;
import com.milktea.web.dto.smartorder.ParsedIntentDto;
import com.milktea.web.dto.smartorder.SmartRecommendRequest;
import com.milktea.web.dto.smartorder.SmartRecommendResponse;
import com.milktea.web.error.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 智能点单编排：加载分店 catalog → LLM 或规则降级 → 白名单校验 → 返回 Top3。
 */
@Service
public class SmartOrderService {

    private static final Logger log = LoggerFactory.getLogger(SmartOrderService.class);
    private static final int TOP_N = 3;

    private final BranchGateService branchGateService;
    private final SmartOrderRateLimiter rateLimiter;
    private final SmartOrderCatalogLoader catalogLoader;
    private final SmartOrderFilter filter;
    private final LlmClient llmClient;
    private final LlmProperties llmProperties;
    private final FallbackIntentParser fallbackIntentParser;
    private final SmartOrderFallbackRanker fallbackRanker;
    private final SmartOrderOptionMapper optionMapper;
    private final SmartOrderMetrics metrics;
    private final SmartOrderStatsRecorder statsRecorder;

    public SmartOrderService(
            BranchGateService branchGateService,
            SmartOrderRateLimiter rateLimiter,
            SmartOrderCatalogLoader catalogLoader,
            SmartOrderFilter filter,
            LlmClient llmClient,
            LlmProperties llmProperties,
            FallbackIntentParser fallbackIntentParser,
            SmartOrderFallbackRanker fallbackRanker,
            SmartOrderOptionMapper optionMapper,
            SmartOrderMetrics metrics,
            SmartOrderStatsRecorder statsRecorder
    ) {
        this.branchGateService = branchGateService;
        this.rateLimiter = rateLimiter;
        this.catalogLoader = catalogLoader;
        this.filter = filter;
        this.llmClient = llmClient;
        this.llmProperties = llmProperties;
        this.fallbackIntentParser = fallbackIntentParser;
        this.fallbackRanker = fallbackRanker;
        this.optionMapper = optionMapper;
        this.metrics = metrics;
        this.statsRecorder = statsRecorder;
    }

    public SmartRecommendResponse recommend(AuthUser user, SmartRecommendRequest req) {
        if (user.role() != Role.CUSTOMER) {
            throw ApiException.forbidden("仅顾客可使用智能点单");
        }
        String query = req.query() == null ? "" : req.query().trim();
        if (query.isEmpty()) {
            throw ApiException.unprocessable("请输入点单需求");
        }
        branchGateService.requireOpenBranchForCustomer(req.branchId());

        try {
            rateLimiter.check(user.id());
        } catch (ApiException ex) {
            if (ex.getStatus() == HttpStatus.TOO_MANY_REQUESTS) {
                safeIncrement(SmartOrderOutcomes.RATE_LIMITED);
            }
            throw ex;
        }

        try {
            return metrics.recordRecommend(() -> doRecommend(req, query));
        } catch (RuntimeException ex) {
            safeIncrement(SmartOrderOutcomes.ERROR);
            throw ex;
        }
    }

    private SmartRecommendResponse doRecommend(SmartRecommendRequest req, String query) {
        Long branchId = req.branchId();
        statsRecorder.incrementDailyBranchCall(branchId);

        List<CatalogItem> catalog = catalogLoader.loadForBranch(branchId);
        if (catalog.isEmpty()) {
            safeIncrement(SmartOrderOutcomes.EMPTY_CATALOG);
            return SmartRecommendResponse.empty(query, "当前门店暂无可推荐商品");
        }

        ParsedIntent intent;
        List<RecommendationDto> recommendations;
        boolean degraded = false;

        try {
            if (!llmProperties.isEnabled() || !llmClient.isConfigured()) {
                throw new com.milktea.service.llm.LlmDisabledException();
            }
            LlmRecommendResult llm = metrics.recordLlm(() -> llmClient.recommend(query, catalog));
            intent = llm.parsedIntent();
            List<CatalogItem> filtered = filter.apply(catalog, intent);
            if (filtered.size() < TOP_N) {
                filtered = filter.relax(catalog, intent);
            }
            Map<Long, CatalogItem> allowed = indexById(filtered.isEmpty() ? catalog : filtered);
            recommendations = validateAndBuild(llm.recommendations(), allowed, intent);
            if (recommendations.isEmpty()) {
                throw new RuntimeException("LLM 未返回有效推荐");
            }
            safeIncrement(SmartOrderOutcomes.SUCCESS);
        } catch (Exception e) {
            log.warn("智能推荐走降级模式: {}", e.getMessage());
            degraded = true;
            intent = fallbackIntentParser.parse(query);
            recommendations = fallbackRanker.rank(catalog, intent, query);
            safeIncrement(SmartOrderOutcomes.DEGRADED);
        }

        return new SmartRecommendResponse(
                query,
                ParsedIntentDto.from(intent),
                degraded,
                null,
                recommendations);
    }

    private void safeIncrement(String outcome) {
        try {
            metrics.incrementRecommend(outcome);
        } catch (Exception e) {
            log.warn("smart order metrics increment failed: {}", e.getMessage());
        }
    }

    private List<RecommendationDto> validateAndBuild(
            List<LlmRecommendation> llmRecs,
            Map<Long, CatalogItem> catalogById,
            ParsedIntent intent
    ) {
        List<RecommendationDto> results = new ArrayList<>();
        int rank = 1;
        for (LlmRecommendation rec : llmRecs) {
            if (results.size() >= TOP_N) {
                break;
            }
            CatalogItem item = catalogById.get(rec.productId());
            if (item == null) {
                log.warn("丢弃 LLM 幻觉 productId={}", rec.productId());
                continue;
            }
            Set<Long> validOptionIds = new HashSet<>();
            Map<Long, SuggestedOptionDto> optionById = new HashMap<>();
            for (var g : item.optionGroups()) {
                for (var v : g.values()) {
                    validOptionIds.add(v.valueId());
                    optionById.put(v.valueId(), new SuggestedOptionDto(g.groupName(), v.valueId(), v.label()));
                }
            }
            List<SuggestedOptionDto> llmOptions = new ArrayList<>();
            for (Long oid : rec.suggestedOptionValueIds()) {
                if (validOptionIds.contains(oid)) {
                    llmOptions.add(optionById.get(oid));
                }
            }
            List<SuggestedOptionDto> options = mergeSuggestedOptions(item, intent, llmOptions);
            results.add(
                    new RecommendationDto(
                            rec.rank() > 0 ? rec.rank() : rank,
                            item.productId(),
                            item.name(),
                            item.price(),
                            item.imageUrl(),
                            rec.reason(),
                            null,
                            options));
            rank++;
        }
        return results;
    }

    /** 以规则映射为底，LLM 有效建议按规格栏名覆盖，保证每组恰好一项。 */
    private List<SuggestedOptionDto> mergeSuggestedOptions(
            CatalogItem item, ParsedIntent intent, List<SuggestedOptionDto> llmOptions) {
        List<SuggestedOptionDto> defaults = optionMapper.map(item, intent);
        if (llmOptions == null || llmOptions.isEmpty()) {
            return defaults;
        }
        if (item.optionGroups() == null || item.optionGroups().isEmpty()) {
            return List.of();
        }
        Map<String, SuggestedOptionDto> byGroup = new HashMap<>();
        for (SuggestedOptionDto o : defaults) {
            if (o.groupName() != null) {
                byGroup.put(o.groupName(), o);
            }
        }
        for (SuggestedOptionDto o : llmOptions) {
            if (o.groupName() != null) {
                byGroup.put(o.groupName(), o);
            }
        }
        List<SuggestedOptionDto> merged = new ArrayList<>();
        for (var g : item.optionGroups()) {
            SuggestedOptionDto picked = byGroup.get(g.groupName());
            if (picked != null) {
                merged.add(picked);
            }
        }
        return merged.isEmpty() ? defaults : merged;
    }

    private Map<Long, CatalogItem> indexById(List<CatalogItem> items) {
        Map<Long, CatalogItem> map = new HashMap<>();
        for (CatalogItem c : items) {
            map.put(c.productId(), c);
        }
        return map;
    }
}
