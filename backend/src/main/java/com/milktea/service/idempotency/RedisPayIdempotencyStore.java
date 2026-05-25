package com.milktea.service.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.milktea.config.IdempotencyProperties;
import com.milktea.web.dto.PayResultDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

public class RedisPayIdempotencyStore implements PayIdempotencyStore {

    private static final Logger log = LoggerFactory.getLogger(RedisPayIdempotencyStore.class);

    /** Lua 占位成功时返回的哨兵，与 COMPLETED/PROCESSING JSON 区分。 */
    private static final String ACQUIRED_MARKER = "ACQUIRED";

    private static final DefaultRedisScript<String> TRY_BEGIN_SCRIPT = new DefaultRedisScript<>(
            """
                    local set = redis.call('SET', KEYS[1], ARGV[1], 'NX', 'EX', ARGV[2])
                    if set then
                      return ARGV[3]
                    end
                    return redis.call('GET', KEYS[1])
                    """,
            String.class
    );

    private static final DefaultRedisScript<Long> RELEASE_IF_PROCESSING_SCRIPT = new DefaultRedisScript<>(
            """
                    local v = redis.call('GET', KEYS[1])
                    if not v then
                      return 0
                    end
                    if string.find(v, '"state":"PROCESSING"') or string.find(v, '"state": "PROCESSING"') then
                      redis.call('DEL', KEYS[1])
                      return 1
                    end
                    return 0
                    """,
            Long.class
    );

    private final StringRedisTemplate redis;
    private final IdempotencyProperties properties;
    private final ObjectMapper objectMapper;

    public RedisPayIdempotencyStore(
            StringRedisTemplate redis,
            IdempotencyProperties properties,
            ObjectMapper objectMapper
    ) {
        this.redis = redis;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public PayIdempotencyBeginResult tryBegin(PayIdempotencyToken token) {
        String processingJson = serialize(IdempotencyRedisEntry.processing());
        long processingSeconds = Math.max(1L, properties.getProcessingTtl().getSeconds());
        String raw = redis.execute(
                TRY_BEGIN_SCRIPT,
                List.of(token.redisKey()),
                processingJson,
                Long.toString(processingSeconds),
                ACQUIRED_MARKER
        );
        if (ACQUIRED_MARKER.equals(raw)) {
            return new PayIdempotencyBeginResult.Acquired();
        }
        IdempotencyRedisEntry entry = parseEntry(raw);
        return toBeginResult(entry);
    }

    @Override
    public void complete(PayIdempotencyToken token, PayResultDto result) {
        String bodyJson;
        try {
            bodyJson = objectMapper.writeValueAsString(result);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("序列化支付结果失败", ex);
        }
        String completedJson = serialize(IdempotencyRedisEntry.completed(bodyJson));
        Duration ttl = properties.getPayTtl();
        redis.opsForValue().set(token.redisKey(), completedJson, ttl);
    }

    @Override
    public void releaseOnFailure(PayIdempotencyToken token) {
        Long released = redis.execute(RELEASE_IF_PROCESSING_SCRIPT, Collections.singletonList(token.redisKey()));
        if (released != null && released == 1L) {
            log.debug("Released pay idempotency placeholder: key={}", token.redisKey());
        }
    }

    private PayIdempotencyBeginResult toBeginResult(IdempotencyRedisEntry entry) {
        if (entry.getState() == IdempotencyEntryState.COMPLETED) {
            PayResultDto dto = deserializeResult(entry.getBody());
            log.debug("Pay idempotency replay hit");
            return new PayIdempotencyBeginResult.Replay(dto);
        }
        if (entry.getState() == IdempotencyEntryState.PROCESSING) {
            return new PayIdempotencyBeginResult.InProgress();
        }
        throw new IllegalStateException("未知幂等状态: " + entry.getState());
    }

    private PayResultDto deserializeResult(String bodyJson) {
        if (bodyJson == null || bodyJson.isBlank()) {
            throw new IllegalStateException("幂等缓存缺少响应体");
        }
        try {
            return objectMapper.readValue(bodyJson, PayResultDto.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("反序列化支付结果失败", ex);
        }
    }

    private String serialize(IdempotencyRedisEntry entry) {
        try {
            return objectMapper.writeValueAsString(entry);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("序列化幂等条目失败", ex);
        }
    }

    private IdempotencyRedisEntry parseEntry(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalStateException("Redis 幂等条目为空");
        }
        try {
            return objectMapper.readValue(raw, IdempotencyRedisEntry.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("反序列化幂等条目失败", ex);
        }
    }
}
