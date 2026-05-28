package com.milktea.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.milktea.service.llm.DeepSeekLlmClient;
import com.milktea.service.llm.LlmClient;
import com.milktea.service.llm.NoOpLlmClient;
import com.milktea.service.ProductTagService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * LLM 客户端装配：开启且配置了 Key 时使用 DeepSeek，否则使用 NoOp 触发降级。
 */
@Configuration
public class LlmConfig {

    @Bean
    @ConditionalOnProperty(name = "milktea.llm.enabled", havingValue = "true", matchIfMissing = true)
    LlmClient deepSeekLlmClient(
            LlmProperties props,
            ObjectMapper objectMapper,
            ProductTagService productTagService
    ) {
        return new DeepSeekLlmClient(props, objectMapper, productTagService);
    }

    @Bean
    @ConditionalOnMissingBean(LlmClient.class)
    LlmClient noOpLlmClient() {
        return new NoOpLlmClient();
    }
}
