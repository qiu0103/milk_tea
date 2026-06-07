package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 自动赠券弹窗配置（自然日频控、回流间隔、Redis 暂存上次登录时间）。
 */
@ConfigurationProperties(prefix = "milktea.promo")
public class PromoGiftProperties {

    /** 回流判定：上次登录日与本次登录日相差的自然日数（默认 3） */
    private int returnInactiveDays = 3;

    /** 登录前 last_login_at 写入 Redis 的 TTL */
    private Duration cachePreviousLoginTtl = Duration.ofMinutes(10);

    /** 当日弹窗频控 Redis key TTL */
    private Duration popupRedisTtl = Duration.ofHours(25);

    private String popupKeyPrefix = "promo:popup:";
    private String prevLoginKeyPrefix = "promo:prev-login:";

    public int getReturnInactiveDays() {
        return returnInactiveDays;
    }

    public void setReturnInactiveDays(int returnInactiveDays) {
        this.returnInactiveDays = returnInactiveDays;
    }

    public Duration getCachePreviousLoginTtl() {
        return cachePreviousLoginTtl;
    }

    public void setCachePreviousLoginTtl(Duration cachePreviousLoginTtl) {
        this.cachePreviousLoginTtl = cachePreviousLoginTtl;
    }

    public Duration getPopupRedisTtl() {
        return popupRedisTtl;
    }

    public void setPopupRedisTtl(Duration popupRedisTtl) {
        this.popupRedisTtl = popupRedisTtl;
    }

    public String getPopupKeyPrefix() {
        return popupKeyPrefix;
    }

    public void setPopupKeyPrefix(String popupKeyPrefix) {
        this.popupKeyPrefix = popupKeyPrefix;
    }

    public String getPrevLoginKeyPrefix() {
        return prevLoginKeyPrefix;
    }

    public void setPrevLoginKeyPrefix(String prevLoginKeyPrefix) {
        this.prevLoginKeyPrefix = prevLoginKeyPrefix;
    }
}
