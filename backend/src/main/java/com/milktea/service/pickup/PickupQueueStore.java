package com.milktea.service.pickup;

import java.util.List;

/** 网点待制作订单队列：支付入队、取餐/退单出队。 */
public interface PickupQueueStore {

    /**
     * 将订单追加到网点队列尾部，并返回排在本单之前的制作秒数之和。
     *
     * @param prepSecondsTotal 本单制作秒数快照，供后续订单累加等待时间
     * @param paidAt           支付时刻，Redis 失败时用于 MySQL 回退查询
     */
    long enqueueAndGetWaitSeconds(long branchId, long orderId, int prepSecondsTotal, java.time.Instant paidAt);

    /** 从网点队列移除订单（确认已取餐或支付后退单时调用）。 */
    void dequeue(long branchId, long orderId);

    /**
     * 批量从网点队列移除多个订单（高并发场景优化）。
     * 使用 Redis Pipeline 减少网络往返次数。
     *
     * @param branchId 网点 ID
     * @param orderIds 要移除的订单 ID 列表
     */
    void dequeueBatch(long branchId, List<Long> orderIds);
}
