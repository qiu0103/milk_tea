package com.milktea.service.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.milktea.config.LlmProperties;
import com.milktea.service.ProductTagService;
import com.milktea.service.smartorder.CatalogItem;
import com.milktea.service.smartorder.ParsedIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 通过 OpenAI 兼容接口调用 DeepSeek，单次请求完成意图解析与 Top3 推荐。
 */
public class DeepSeekLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(DeepSeekLlmClient.class);

    private final LlmProperties props;
    private final ObjectMapper objectMapper;
    private final ProductTagService productTagService;
    private final RestClient restClient;

    public DeepSeekLlmClient(LlmProperties props, ObjectMapper objectMapper, ProductTagService productTagService) {
        this.props = props;
        this.objectMapper = objectMapper;
        this.productTagService = productTagService;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofMillis(props.getTimeoutMs()));
        this.restClient =
                RestClient.builder()
                        .baseUrl(trimTrailingSlash(props.getBaseUrl()))
                        .requestFactory(factory)
                        .build();
    }

    @Override
    public boolean isConfigured() {
        return props.isConfigured();
    }

    @Override
    public LlmRecommendResult recommend(String userQuery, List<CatalogItem> catalog) {
        if (!props.isEnabled() || !isConfigured()) {
            throw new LlmDisabledException();
        }
        String systemPrompt = buildSystemPrompt();
        Map<String, Object> userPayload = Map.of("userQuery", userQuery, "catalog", catalog);
        String userContent;
        try {
            userContent = objectMapper.writeValueAsString(userPayload);
        } catch (Exception e) {
            throw new LlmException("序列化 LLM 请求失败", e);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.getModel());
        body.put("temperature", props.getTemperature());
        body.put("response_format", Map.of("type", "json_object"));
        body.put(
                "messages",
                List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userContent)));

        String raw;
        try {
            raw =
                    restClient
                            .post()
                            .uri("/v1/chat/completions")
                            .header("Authorization", "Bearer " + props.getApiKey())
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(body)
                            .retrieve()
                            .body(String.class);
        } catch (Exception e) {
            throw new LlmException("DeepSeek HTTP 调用失败", e);
        }

        return parseResponse(raw);
    }

    private String buildSystemPrompt() {
        String tagLegend = productTagService.buildTagLegendForPrompt();
        return """
                你是奶茶店智能点单助手。根据用户自然语言与可售商品列表，完成：
                1. 解析用户意图为 parsedIntent（JSON）
                2. 从可售商品中选出最匹配的 3 款，输出 recommendations

                规则：
                - 只能从给定 productId 中选择，禁止编造
                - recommendations 最多 3 条，按 rank 1-3 排序
                - reason 用一句中文说明匹配原因
                - suggestedOptionValueIds 必须来自该商品的 optionGroups 中的 valueId
                - 用户说「便宜」对应 pricePreference=low；「少糖」对应 sugarPreference=less
                - 用户说「果茶」对应 categories 含 fruit_tea

                标签 code 说明："""
                + tagLegend
                + """

                输出严格 JSON，schema：
                {
                  "parsedIntent": {
                    "categories": [],
                    "temperatures": [],
                    "pricePreference": "low|medium|high|any",
                    "sugarPreference": "none|less|normal|more|any",
                    "flavors": [],
                    "keywords": [],
                    "excludeCategories": []
                  },
                  "recommendations": [
                    { "productId": 1, "rank": 1, "reason": "...", "suggestedOptionValueIds": [10, 20] }
                  ]
                }
                """;
    }

    private LlmRecommendResult parseResponse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new LlmException("DeepSeek 返回空响应");
        }
        try {
            JsonNode root = objectMapper.readTree(raw);
            String content = root.path("choices").path(0).path("message").path("content").asText(null);
            if (content == null || content.isBlank()) {
                throw new LlmException("DeepSeek 无 content 字段");
            }
            JsonNode json = objectMapper.readTree(content);
            ParsedIntent intent = parseIntent(json.path("parsedIntent"));
            List<LlmRecommendation> recs = new ArrayList<>();
            for (JsonNode r : json.path("recommendations")) {
                List<Long> optionIds = new ArrayList<>();
                for (JsonNode oid : r.path("suggestedOptionValueIds")) {
                    if (oid.isNumber()) {
                        optionIds.add(oid.longValue());
                    }
                }
                recs.add(
                        new LlmRecommendation(
                                r.path("productId").asLong(),
                                r.path("rank").asInt(recs.size() + 1),
                                r.path("reason").asText(""),
                                optionIds));
            }
            return new LlmRecommendResult(intent, recs);
        } catch (LlmException e) {
            throw e;
        } catch (Exception e) {
            log.debug("LLM 响应解析失败");
            throw new LlmException("解析 DeepSeek JSON 失败", e);
        }
    }

    private ParsedIntent parseIntent(JsonNode node) {
        if (node == null || node.isMissingNode()) {
            return ParsedIntent.empty();
        }
        return new ParsedIntent(
                readStringArray(node, "categories"),
                readStringArray(node, "temperatures"),
                node.path("pricePreference").asText("any"),
                node.path("sugarPreference").asText("any"),
                readStringArray(node, "flavors"),
                readStringArray(node, "keywords"),
                readStringArray(node, "excludeCategories"));
    }

    private List<String> readStringArray(JsonNode node, String field) {
        List<String> out = new ArrayList<>();
        for (JsonNode n : node.path(field)) {
            if (n.isTextual()) {
                out.add(n.asText());
            }
        }
        return out;
    }

    private static String trimTrailingSlash(String url) {
        if (url == null) {
            return "";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
