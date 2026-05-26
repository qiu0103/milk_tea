package com.milktea.service.pickup;

import com.milktea.config.PickupQueueProperties;
import com.milktea.domain.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RedisProductPrepStoreTest {

    @Mock
    private StringRedisTemplate redis;
    @Mock
    private HashOperations<String, Object, Object> hashOps;
    @Mock
    private com.milktea.repository.ProductRepository productRepository;

    private RedisProductPrepStore store;

    @BeforeEach
    void setUp() {
        PickupQueueProperties properties = new PickupQueueProperties();
        store = new RedisProductPrepStore(properties, redis, productRepository);
    }

    @Test
    void getPrepSecondsBatch_usesHmgetAndBackfillsMisses() {
        when(redis.opsForHash()).thenReturn(hashOps);
        when(hashOps.multiGet(eq("milktea:product:prep"), anyList()))
                .thenReturn(Arrays.asList("90", null));

        Product p = new Product();
        p.setId(2L);
        p.setPrepSeconds(150);
        when(productRepository.findAllById(List.of(2L))).thenReturn(List.of(p));

        Map<Long, Integer> result = store.getPrepSecondsBatch(List.of(1L, 2L));

        assertEquals(90, result.get(1L));
        assertEquals(150, result.get(2L));
        verify(hashOps).put("milktea:product:prep", "2", "150");
    }

    @Test
    void getPrepSecondsBatch_emptyInput_returnsEmptyMap() {
        assertEquals(Map.of(), store.getPrepSecondsBatch(List.of()));
    }
}
