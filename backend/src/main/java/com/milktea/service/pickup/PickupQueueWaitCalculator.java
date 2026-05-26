package com.milktea.service.pickup;

import com.milktea.repository.ShopOrderRepository;
import org.springframework.stereotype.Component;

import java.time.Instant;

/** Redis 不可用时的排队等待秒数计算器，按 MySQL 中更早支付的制作中订单聚合。 */
@Component
public class PickupQueueWaitCalculator {

    private final ShopOrderRepository shopOrderRepository;

    public PickupQueueWaitCalculator(ShopOrderRepository shopOrderRepository) {
        this.shopOrderRepository = shopOrderRepository;
    }

    /**
     * 统计同网点、支付时间早于本单的制作中订单的制作秒数之和（不含本单）。
     * 条件：{@code status = PREPARING AND paid_at < paidAt}。
     */
    public long sumAheadFromMysql(long branchId, long orderId, Instant paidAt) {
        Long sum = shopOrderRepository.sumPrepSecondsAheadInQueue(branchId, orderId, paidAt);
        return sum != null ? sum : 0L;
    }
}
