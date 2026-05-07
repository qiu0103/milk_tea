package com.milktea.domain;

public enum CartItemStatus {
    /** 在购物车中，顾客可见可编辑 */
    IN_CART,
    /** 已提交订单、待支付（占用订单） */
    PENDING_PAYMENT,
    /** 支付完成后的归档状态 */
    PAID
}
