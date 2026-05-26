package com.milktea.domain;

/** 订单状态业务判断，集中兼容 {@link OrderStatus#PAID} 历史数据。 */
public final class OrderStatuses {

    private OrderStatuses() {
    }

    /** 在待制作队列中（仅新单支付后的 PREPARING）。 */
    public static boolean isInPrepQueue(OrderStatus s) {
        return s == OrderStatus.PREPARING;
    }

    /** 支付已成功且未退单（计榜/积分/日历）。 */
    public static boolean isPaidLike(OrderStatus s) {
        return s == OrderStatus.PREPARING || s == OrderStatus.PICKED_UP || s == OrderStatus.PAID;
    }

    /** 已取餐或历史 PAID（上线前已支付完成）。 */
    public static boolean isPickedUpLike(OrderStatus s) {
        return s == OrderStatus.PICKED_UP || s == OrderStatus.PAID;
    }

    /** 是否为制作中（待取餐队列中），用于 UI 与退单/预估展示。 */
    public static boolean isPreparing(OrderStatus s) {
        return isInPrepQueue(s);
    }
}
