package com.milktea.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * 主配置排除了 Redis 自动配置；销量榜开启时显式导入，避免仅依赖 yaml on-property 未生效。
 */
@Configuration
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
@Import(RedisAutoConfiguration.class)
public class BranchSalesRankRedisAutoConfiguration {
}
