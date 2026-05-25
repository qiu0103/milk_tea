package com.milktea.config;

import com.milktea.service.idempotency.PayIdempotencyStore;
import com.milktea.service.idempotency.RedisPayIdempotencyStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * 支付幂等依赖 Redis；主配置默认排除 Redis 自动配置，开启幂等模块时显式导入。
 */
@Configuration
@ConditionalOnProperty(prefix = "milktea.idempotency.redis", name = "enabled", havingValue = "true")
@Import(RedisAutoConfiguration.class)
public class IdempotencyAutoConfiguration {

    @Bean
    @ConditionalOnBean(StringRedisTemplate.class)
    @ConditionalOnMissingBean(PayIdempotencyStore.class)
    PayIdempotencyStore redisPayIdempotencyStore(
            StringRedisTemplate redis,
            IdempotencyProperties properties,
            com.fasterxml.jackson.databind.ObjectMapper objectMapper
    ) {
        return new RedisPayIdempotencyStore(redis, properties, objectMapper);
    }
}
