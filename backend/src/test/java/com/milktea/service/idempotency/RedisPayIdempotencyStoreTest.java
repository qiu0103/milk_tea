package com.milktea.service.idempotency;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.milktea.config.IdempotencyProperties;
import com.milktea.web.dto.PayResultDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisPayIdempotencyStoreTest {

    private static final PayIdempotencyToken TOKEN =
            PayIdempotencyToken.pay("milktea:idem:", 7L, 42L);

    @Mock
    private StringRedisTemplate redis;
    @Mock
    private ValueOperations<String, String> valueOps;

    private RedisPayIdempotencyStore store;

    @BeforeEach
    void setUp() {
        IdempotencyProperties properties = new IdempotencyProperties();
        properties.setProcessingTtl(Duration.ofSeconds(60));
        properties.setPayTtl(Duration.ofHours(24));
        store = new RedisPayIdempotencyStore(redis, properties, new ObjectMapper());
    }

    @Test
    void tryBegin_acquired_returnsAcquiredNotInProgress() {
        when(redis.execute(any(DefaultRedisScript.class), eq(List.of(TOKEN.redisKey())), any(), any(), any()))
                .thenReturn("ACQUIRED");

        PayIdempotencyBeginResult result = store.tryBegin(TOKEN);

        assertInstanceOf(PayIdempotencyBeginResult.Acquired.class, result);
    }

    @Test
    void tryBegin_completed_returnsReplay() {
        PayResultDto cached = new PayResultDto(42L, "NO42", "PAID", true);
        String completedJson;
        try {
            completedJson = new ObjectMapper().writeValueAsString(
                    IdempotencyRedisEntry.completed(new ObjectMapper().writeValueAsString(cached))
            );
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
        when(redis.execute(any(DefaultRedisScript.class), eq(List.of(TOKEN.redisKey())), any(), any(), any()))
                .thenReturn(completedJson);

        PayIdempotencyBeginResult result = store.tryBegin(TOKEN);

        assertInstanceOf(PayIdempotencyBeginResult.Replay.class, result);
        assertEquals(cached, ((PayIdempotencyBeginResult.Replay) result).result());
    }

    @Test
    void tryBegin_processing_returnsInProgress() {
        String processingJson;
        try {
            processingJson = new ObjectMapper().writeValueAsString(IdempotencyRedisEntry.processing());
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
        when(redis.execute(any(DefaultRedisScript.class), eq(List.of(TOKEN.redisKey())), any(), any(), any()))
                .thenReturn(processingJson);

        PayIdempotencyBeginResult result = store.tryBegin(TOKEN);

        assertInstanceOf(PayIdempotencyBeginResult.InProgress.class, result);
    }

    @Test
    void complete_writesCompletedEntryWithConfiguredTtl() {
        when(redis.opsForValue()).thenReturn(valueOps);
        PayResultDto result = new PayResultDto(42L, "NO42", "PAID", false);

        store.complete(TOKEN, result);

        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOps).set(eq(TOKEN.redisKey()), jsonCaptor.capture(), eq(Duration.ofHours(24)));
        try {
            IdempotencyRedisEntry entry = new ObjectMapper().readValue(jsonCaptor.getValue(), IdempotencyRedisEntry.class);
            assertEquals(IdempotencyEntryState.COMPLETED, entry.getState());
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
