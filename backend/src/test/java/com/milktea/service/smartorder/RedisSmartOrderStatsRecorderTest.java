package com.milktea.service.smartorder;

import com.milktea.config.SmartOrderStatsProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisSmartOrderStatsRecorderTest {

    @Mock
    private StringRedisTemplate redis;
    @Mock
    private HashOperations<String, Object, Object> hashOps;

    private SmartOrderStatsProperties properties;
    private RedisSmartOrderStatsRecorder recorder;

    @BeforeEach
    void setUp() {
        properties = new SmartOrderStatsProperties();
        properties.setEnabled(true);
        properties.setKeyPrefix("milktea:smart-order:stats:");
        properties.setTtlDays(90);
        recorder = new RedisSmartOrderStatsRecorder(properties, redis);
    }

    @Test
    void incrementDailyBranchCall_incrementsHashAndSetsTtl() {
        when(redis.opsForHash()).thenReturn(hashOps);

        recorder.incrementDailyBranchCall(3L);

        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        verify(hashOps).increment(keyCaptor.capture(), eq("3"), eq(1L));
        assertThat(keyCaptor.getValue()).startsWith("milktea:smart-order:stats:day:");
        verify(redis).expire(keyCaptor.getValue(), Duration.ofDays(90));
    }

    @Test
    void incrementDailyBranchCall_skipsWhenDisabled() {
        properties.setEnabled(false);

        recorder.incrementDailyBranchCall(3L);

        verify(redis, never()).opsForHash();
    }

    @Test
    void getDailyCountsByBranch_parsesHashEntries() {
        when(redis.opsForHash()).thenReturn(hashOps);
        when(hashOps.entries(anyString())).thenReturn(Map.of("1", "38", "3", "45"));

        Map<Long, Long> counts = recorder.getDailyCountsByBranch(LocalDate.of(2026, 7, 8));

        assertThat(counts).containsEntry(1L, 38L).containsEntry(3L, 45L);
    }

    @Test
    void getDailyCountsByBranch_returnsEmptyWhenDisabled() {
        properties.setEnabled(false);

        Map<Long, Long> counts = recorder.getDailyCountsByBranch(LocalDate.of(2026, 7, 8));

        assertThat(counts).isEmpty();
        verify(redis, never()).opsForHash();
    }
}
