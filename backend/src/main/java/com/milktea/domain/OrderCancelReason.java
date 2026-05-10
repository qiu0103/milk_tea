package com.milktea.domain;

public enum OrderCancelReason {
    /** 支付完成后在服务端配置的短时窗口内由用户发起退单 */
    USER_PAY_WINDOW,
    /** 库存不足或扣减失败等（与历史库中 cancel_reason = STOCK_ERROR 一致） */
    STOCK_ERROR,
    /** 待支付超时系统自动关单（与历史库中 cancel_reason = TIMEOUT_CLOSE 一致） */
    TIMEOUT_CLOSE,
    /** 用户主动取消（与历史库中 cancel_reason = USER_CANCEL 一致，与支付后限时退单 {@link #USER_PAY_WINDOW} 区分） */
    USER_CANCEL
}
