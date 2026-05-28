package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 智能点单业务配置：限流、缓存 TTL 等。
 */
@ConfigurationProperties(prefix = "milktea.smart-order")
public class SmartOrderProperties {

    /** 同一顾客每分钟最多调用推荐接口次数。 */
    private int rateLimitPerMinute = 10;
    /** 相同 branchId+query 缓存秒数，0 表示不缓存。 */
    private int cacheTtlSeconds = 0;

    public int getRateLimitPerMinute() {
        return rateLimitPerMinute;
    }

    public void setRateLimitPerMinute(int rateLimitPerMinute) {
        this.rateLimitPerMinute = rateLimitPerMinute;
    }

    public int getCacheTtlSeconds() {
        return cacheTtlSeconds;
    }

    public void setCacheTtlSeconds(int cacheTtlSeconds) {
        this.cacheTtlSeconds = cacheTtlSeconds;
    }
}
