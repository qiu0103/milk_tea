package com.milktea.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

@Configuration
public class PaySideEffectExecutorConfig {

    @Bean(name = "paySideEffectExecutor")
    public Executor paySideEffectExecutor(PaySideEffectProperties properties) {
        int poolSize = Math.max(1, properties.getPoolSize());
        ThreadFactory tf = r -> {
            Thread t = new Thread(r, "pay-side-effect");
            t.setDaemon(false);
            return t;
        };
        return Executors.newFixedThreadPool(poolSize, tf);
    }
}
