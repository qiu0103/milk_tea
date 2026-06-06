package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "milktea.idempotency.redis")
public class IdempotencyProperties {

    private boolean enabled = true;
    private String keyPrefix = "milktea:idem:";
    private Duration payTtl = Duration.ofHours(24);
    private Duration processingTtl = Duration.ofSeconds(60);

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public void setKeyPrefix(String keyPrefix) {
        this.keyPrefix = keyPrefix;
    }

    public Duration getPayTtl() {
        return payTtl;
    }

    public void setPayTtl(Duration payTtl) {
        this.payTtl = payTtl;
    }

    public Duration getProcessingTtl() {
        return processingTtl;
    }

    public void setProcessingTtl(Duration processingTtl) {
        this.processingTtl = processingTtl;
    }

    public String payKey(long userId, long orderId) {
        return keyPrefix + "pay:" + userId + ":" + orderId;
    }
}
