package com.milktea.service.smartorder;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SmartOrderMetricsTest {

    private SimpleMeterRegistry registry;
    private SmartOrderMetrics metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        metrics = new SmartOrderMetrics(registry);
    }

    @Test
    void incrementRecommend_incrementsCounterByOutcome() {
        metrics.incrementRecommend(SmartOrderOutcomes.SUCCESS);
        metrics.incrementRecommend(SmartOrderOutcomes.SUCCESS);
        metrics.incrementRecommend(SmartOrderOutcomes.DEGRADED);

        assertThat(registry.get("smart_order.recommend.total")
                .tag("outcome", SmartOrderOutcomes.SUCCESS)
                .counter()
                .count()).isEqualTo(2.0);
        assertThat(registry.get("smart_order.recommend.total")
                .tag("outcome", SmartOrderOutcomes.DEGRADED)
                .counter()
                .count()).isEqualTo(1.0);
    }

    @Test
    void recordRecommend_recordsDuration() {
        metrics.recordRecommend(() -> "ok");

        assertThat(registry.get("smart_order.recommend.duration").timer().count()).isEqualTo(1);
    }

    @Test
    void recordLlm_recordsDuration() {
        metrics.recordLlm(() -> 42);

        assertThat(registry.get("smart_order.llm.duration").timer().count()).isEqualTo(1);
    }
}
