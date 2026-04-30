package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "milktea.order")
public class OrderProperties {

    /**
     * 待支付订单超过该时长仍未支付则自动取消（从创建时间起算）。
     */
    private Duration pendingPaymentTimeout = Duration.ofMinutes(15);

    public Duration getPendingPaymentTimeout() {
        return pendingPaymentTimeout;
    }

    public void setPendingPaymentTimeout(Duration pendingPaymentTimeout) {
        this.pendingPaymentTimeout = pendingPaymentTimeout;
    }
}
