package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "milktea.cart")
public class CartProperties {

    private long payReconcileIntervalMs = 10_000;

    public long getPayReconcileIntervalMs() {
        return payReconcileIntervalMs;
    }

    public void setPayReconcileIntervalMs(long payReconcileIntervalMs) {
        this.payReconcileIntervalMs = payReconcileIntervalMs;
    }
}
