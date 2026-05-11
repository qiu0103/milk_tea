package com.milktea.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

@Configuration
public class OrderImportExecutorConfig {

    @Bean(name = "orderImportExecutor")
    public Executor orderImportExecutor() {
        ThreadFactory tf = r -> {
            Thread t = new Thread(r, "order-import");
            t.setDaemon(true);
            return t;
        };
        return Executors.newSingleThreadExecutor(tf);
    }
}
