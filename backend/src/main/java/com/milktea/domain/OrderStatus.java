package com.milktea.domain;

public enum OrderStatus {
    PENDING_PAYMENT,
    /** 支付成功后制作中 */
    PREPARING,
    /** 网点确认已取餐（终态） */
    PICKED_UP,
    /**
     * @deprecated 历史数据兼容（等价已取餐）；新单支付后写入 {@link #PREPARING}
     */
    PAID,
    /** 超时未支付等场景关闭订单 */
    CANCELLED,
    /** 支付完成后用户在允许时限内主动退单（与未支付取消区分） */
    USER_CANCELLED_AFTER_PAY
}
