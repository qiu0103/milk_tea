package com.milktea.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@ConditionalOnProperty(prefix = "milktea.idempotency.redis", name = "enabled", havingValue = "true")
@Import(RedisAutoConfiguration.class)
public class IdempotencyRedisAutoConfiguration {
}
