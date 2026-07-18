package com.milktea.service.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.milktea.config.IdempotencyProperties;
import com.milktea.web.dto.PayResultDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * 支付幂等 Redis 实现。用属性开关而非 {@code @ConditionalOnBean(StringRedisTemplate)}，
 * 避免组件扫描早于 Redis 自动配置导致 Bean 被跳过、NoOp 也未挂上。
 */
@Component
@ConditionalOnProperty(prefix = "milktea.idempotency.redis", name = "enabled", havingValue = "true")
public class RedisPayIdempotencyStore implements PayIdempotencyStore {

    private static final Logger log = LoggerFactory.getLogger(RedisPayIdempotencyStore.class);

    private final IdempotencyProperties properties;
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public RedisPayIdempotencyStore(
            IdempotencyProperties properties,
            StringRedisTemplate redis,
            ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    @Override
    public PayIdempotencyBeginResult tryBegin(PayIdempotencyToken token) {
        String key = properties.payKey(token.userId(), token.orderId());
        String processingJson = processingPayload();
        Boolean acquired = redis.opsForValue().setIfAbsent(
                key,
                processingJson,
                properties.getProcessingTtl()
        );
        if (Boolean.TRUE.equals(acquired)) {
            return PayIdempotencyBeginResult.acquired();
        }
        String raw = redis.opsForValue().get(key);
        if (raw == null) {
            return PayIdempotencyBeginResult.acquired();
        }
        return parseExisting(raw);
    }

    @Override
    public void complete(PayIdempotencyToken token, PayResultDto result) {
        String key = properties.payKey(token.userId(), token.orderId());
        try {
            ObjectNode node = objectMapper.createObjectNode();
            node.put("state", IdempotencyState.COMPLETED.name());
            node.put("httpStatus", 200);
            node.put("body", objectMapper.writeValueAsString(result));
            redis.opsForValue().set(
                    key,
                    objectMapper.writeValueAsString(node),
                    properties.getPayTtl()
            );
        } catch (JsonProcessingException ex) {
            log.warn("Pay idempotency complete serialize failed: key={}", key, ex);
        }
    }


    //支付业务出现异常，删除key
    @Override
    public void releaseOnFailure(PayIdempotencyToken token) {
        String key = properties.payKey(token.userId(), token.orderId());
        try {
            String raw = redis.opsForValue().get(key);
            if (raw == null) {
                return;
            }
            JsonNode node = objectMapper.readTree(raw);
            if (IdempotencyState.PROCESSING.name().equals(node.path("state").asText())) {
                redis.delete(key);
            }
        } catch (Exception ex) {
            log.warn("Pay idempotency release failed: key={}", key, ex);
        }
    }

    private PayIdempotencyBeginResult parseExisting(String raw) {
        try {
            JsonNode node = objectMapper.readTree(raw);
            String state = node.path("state").asText();
            if (IdempotencyState.COMPLETED.name().equals(state)) {
                //已经支付成功了，获取到支付结果
                String body = node.path("body").asText(null);
                if (body != null) {
                    PayResultDto dto = objectMapper.readValue(body, PayResultDto.class);
                    return PayIdempotencyBeginResult.completed(dto);
                }
            }
            return PayIdempotencyBeginResult.processing();
        } catch (JsonProcessingException ex) {
            log.warn("Pay idempotency parse failed: {}", raw, ex);
            return PayIdempotencyBeginResult.processing();
        }
    }

    private String processingPayload() {
        try {
            ObjectNode node = objectMapper.createObjectNode();
            node.put("state", IdempotencyState.PROCESSING.name());
            node.put("createdAt", Instant.now().toString());
            return objectMapper.writeValueAsString(node);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
