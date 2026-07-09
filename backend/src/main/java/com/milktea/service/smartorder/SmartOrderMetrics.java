package com.milktea.service.smartorder;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.function.Supplier;

/**
 * 智能点单调用计数与耗时，供 Micrometer / Actuator 采集。
 */
@Component
public class SmartOrderMetrics {

    private final MeterRegistry meterRegistry;
    private final Timer recommendTimer;
    private final Timer llmTimer;

    public SmartOrderMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.recommendTimer = Timer.builder("smart_order.recommend.duration")
                .description("智能点单推荐端到端耗时")
                .register(meterRegistry);
        this.llmTimer = Timer.builder("smart_order.llm.duration")
                .description("智能点单 LLM 调用耗时")
                .register(meterRegistry);
    }

    public void incrementRecommend(String outcome) {
        meterRegistry.counter("smart_order.recommend.total", "outcome", outcome).increment();
    }

    public <T> T recordRecommend(Supplier<T> action) {
        return recommendTimer.record(action);
    }

    public <T> T recordLlm(Supplier<T> action) {
        return llmTimer.record(action);
    }
}
