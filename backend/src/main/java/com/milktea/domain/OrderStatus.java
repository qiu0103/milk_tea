package com.milktea.domain;

public enum OrderStatus {
    PENDING_PAYMENT,
    PAID,
    /** 超时未支付等场景关闭订单 */
    CANCELLED,
    /** 支付完成后用户在允许时限内主动退单（与未支付取消区分） */
    USER_CANCELLED_AFTER_PAY
}
