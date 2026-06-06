package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 订单优惠券结算性能相关配置。
 */
@ConfigurationProperties(prefix = "milktea.coupon")
public class CouponProperties {

    /** 可用券列表内存缓存 TTL（秒）；0 表示禁用。 */
    private int eligibleCacheTtlSeconds = 45;

    public int getEligibleCacheTtlSeconds() {
        return eligibleCacheTtlSeconds;
    }

    public void setEligibleCacheTtlSeconds(int eligibleCacheTtlSeconds) {
        this.eligibleCacheTtlSeconds = eligibleCacheTtlSeconds;
    }
}
