package com.milktea.domain;

public enum OrderStatus {
    PENDING_PAYMENT,
    PAID,
    /** 超时未支付等场景关闭订单 */
    CANCELLED
}
