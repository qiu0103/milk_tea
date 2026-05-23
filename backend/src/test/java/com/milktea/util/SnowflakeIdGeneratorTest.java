package com.milktea.util;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SnowflakeIdGeneratorTest {

    private static final Instant EPOCH = Instant.parse("2024-01-01T00:00:00+08:00");
    private static final Pattern ORDER_NO_PATTERN = Pattern.compile("^O\\d{15}$");
    private static final long MAX_15_DIGIT = 999_999_999_999_999L;

    @Test
    void generatesUniqueIds() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(EPOCH, 1);
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < 10_000; i++) {
            assertTrue(ids.add(generator.nextId()), "duplicate id at iteration " + i);
        }
    }

    @Test
    void idFitsWithinFifteenDecimalDigits() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(EPOCH, 31);
        for (int i = 0; i < 1_000; i++) {
            long id = generator.nextId();
            assertTrue(id >= 0);
            assertTrue(id <= MAX_15_DIGIT, "id exceeds 15 decimal digits: " + id);
        }
    }

    @Test
    void orderNoFormatUsesFifteenDigitsAfterPrefixO() {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(EPOCH, 0);
        String datePart = "20260523";
        String orderNo = "O" + datePart + String.format("%07d", generator.nextId() % 10_000_000L);
        assertTrue(ORDER_NO_PATTERN.matcher(orderNo).matches(), orderNo);
        assertTrue(orderNo.startsWith("O" + datePart), orderNo);
    }

    @Test
    void rejectsInvalidWorkerId() {
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(EPOCH, -1));
        assertThrows(IllegalArgumentException.class, () -> new SnowflakeIdGenerator(EPOCH, 32));
    }

    @Test
    void concurrentGenerationProducesUniqueIds() throws InterruptedException {
        SnowflakeIdGenerator generator = new SnowflakeIdGenerator(EPOCH, 2);
        int threads = 8;
        int perThread = 500;
        Set<Long> ids = java.util.Collections.synchronizedSet(new HashSet<>());
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (int t = 0; t < threads; t++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        for (int i = 0; i < perThread; i++) {
                            ids.add(generator.nextId());
                        }
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertTrue(done.await(30, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }

        assertEquals(threads * perThread, ids.size());
    }
}
