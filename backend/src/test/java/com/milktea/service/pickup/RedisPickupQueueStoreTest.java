package com.milktea.service.pickup;

import com.milktea.config.PickupQueueProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisPickupQueueStoreTest {

    private static final long BRANCH_ID = 1L;
    private static final long ORDER_ID = 100L;
    private static final int PREP_TOTAL = 120;

    @Mock
    private StringRedisTemplate redis;
    @Mock
    private PickupQueueWaitCalculator waitCalculator;

    private PickupQueueProperties properties;
    private RedisPickupQueueStore store;

    @BeforeEach
    void setUp() {
        properties = new PickupQueueProperties();
        store = new RedisPickupQueueStore(properties, redis, waitCalculator);
    }

    @Test
    void enqueue_passesQueueOrderPrepAndWaitTotalKeys() {
        when(redis.execute(any(DefaultRedisScript.class), anyList(), eq("100"), eq("120"))).thenReturn(0L);

        long wait = store.enqueueAndGetWaitSeconds(BRANCH_ID, ORDER_ID, PREP_TOTAL, Instant.now());

        assertEquals(0L, wait);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(redis).execute(any(DefaultRedisScript.class), keysCaptor.capture(), eq("100"), eq("120"));
        List<String> keys = keysCaptor.getValue();
        assertEquals(properties.branchQueueKey(BRANCH_ID), keys.get(0));
        assertEquals(properties.getOrderPrepKey(), keys.get(1));
        assertEquals(properties.branchWaitTotalKey(BRANCH_ID), keys.get(2));
    }

    @Test
    void enqueue_returnsWaitFromLua() {
        when(redis.execute(any(DefaultRedisScript.class), anyList(), eq("100"), eq("120"))).thenReturn(240L);

        long wait = store.enqueueAndGetWaitSeconds(BRANCH_ID, ORDER_ID, PREP_TOTAL, Instant.now());

        assertEquals(240L, wait);
    }

    @Test
    void enqueue_onRedisFailure_fallsBackToMysql() {
        when(redis.execute(any(DefaultRedisScript.class), anyList(), eq("100"), eq("120")))
                .thenThrow(new RuntimeException("redis down"));
        Instant paidAt = Instant.parse("2026-05-26T10:00:00Z");
        when(waitCalculator.sumAheadFromMysql(BRANCH_ID, ORDER_ID, paidAt)).thenReturn(180L);

        long wait = store.enqueueAndGetWaitSeconds(BRANCH_ID, ORDER_ID, PREP_TOTAL, paidAt);

        assertEquals(180L, wait);
    }

    @Test
    void dequeue_passesWaitTotalKey() {
        when(redis.execute(any(DefaultRedisScript.class), anyList(), eq("100"))).thenReturn(1L);

        store.dequeue(BRANCH_ID, ORDER_ID);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> keysCaptor = ArgumentCaptor.forClass(List.class);
        verify(redis).execute(any(DefaultRedisScript.class), keysCaptor.capture(), eq("100"));
        List<String> keys = keysCaptor.getValue();
        assertEquals(3, keys.size());
        assertEquals(properties.branchWaitTotalKey(BRANCH_ID), keys.get(2));
    }
}
