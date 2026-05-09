package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "milktea.order")
public class OrderProperties {

    /**
     * 待支付订单超过该时长仍未支付则自动取消（从创建时间起算）。
     */
    private Duration pendingPaymentTimeout = Duration.ofMinutes(15);

    /**
     * 支付完成后，用户可在此时间内发起退单（从 {@link com.milktea.domain.ShopOrder#getPaidAt} 起算）。
     */
    private Duration cancelAfterPayWindow = Duration.ofMinutes(3);

    public Duration getPendingPaymentTimeout() {
        return pendingPaymentTimeout;
    }

    public void setPendingPaymentTimeout(Duration pendingPaymentTimeout) {
        this.pendingPaymentTimeout = pendingPaymentTimeout;
    }

    public Duration getCancelAfterPayWindow() {
        return cancelAfterPayWindow;
    }

    public void setCancelAfterPayWindow(Duration cancelAfterPayWindow) {
        this.cancelAfterPayWindow = cancelAfterPayWindow;
    }
}
