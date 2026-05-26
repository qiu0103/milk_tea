package com.milktea.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

@Configuration
public class OrderImportExecutorConfig {

    /** 处理订单导入executor的 orderImportExecutor 逻辑。 */
    @Bean(name = "orderImportExecutor")
    public Executor orderImportExecutor() {
        ThreadFactory tf = r -> {
            /** 处理订单导入executor的 Thread 逻辑。 */
            Thread t = new Thread(r, "order-import");
            t.setDaemon(true);
            return t;
        };
        return Executors.newSingleThreadExecutor(tf);
    }
}
