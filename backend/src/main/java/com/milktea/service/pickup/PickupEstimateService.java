package com.milktea.service.pickup;

import com.milktea.domain.OrderItem;
import com.milktea.domain.ShopOrder;
import com.milktea.repository.ShopOrderRepository;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * 支付成功后计算并持久化预估取餐时刻。
 * <p>
 * 公式：{@code estimated_pickup_at = paid_at + 前方排队制作秒数 + 本单制作秒数}。
 * 前方排队秒数由 {@link PickupQueueStore} 维护（Redis 优先，失败时回退 MySQL 聚合）。
 */
@Service
public class PickupEstimateService {

    private final ProductPrepStore productPrepStore;
    private final PickupQueueStore pickupQueueStore;
    private final ShopOrderRepository shopOrderRepository;

    public PickupEstimateService(
            ProductPrepStore productPrepStore,
            PickupQueueStore pickupQueueStore,
            ShopOrderRepository shopOrderRepository
    ) {
        this.productPrepStore = productPrepStore;
        this.pickupQueueStore = pickupQueueStore;
        this.shopOrderRepository = shopOrderRepository;
    }

    /**
     * 汇总订单各明细的制作秒数（单杯时长 × 数量），时长来自 {@link ProductPrepStore}。
     */
    public int calculatePrepSecondsTotal(List<OrderItem> items) {
        int total = 0;
        for (OrderItem item : items) {
            int prep = productPrepStore.getPrepSeconds(item.getProductId());
            total += prep * item.getQuantity();
        }
        return total;
    }

    /**
     * 支付成功后入队并写入 {@code prep_seconds_total}、{@code estimated_pickup_at}。
     * 若已存在预估字段则跳过（幂等，避免重复入队）。
     */
    @Transactional
    public void applyAfterPayment(ShopOrder order) {
        Hibernate.initialize(order.getItems());
        Hibernate.initialize(order.getBranch());
        if (order.getPaidAt() == null || order.getBranch() == null) {
            return;
        }
        if (order.getEstimatedPickupAt() != null && order.getPrepSecondsTotal() != null) {
            return;
        }
        int prepTotal = calculatePrepSecondsTotal(order.getItems());
        long queueWait = pickupQueueStore.enqueueAndGetWaitSeconds(
                order.getBranch().getId(),
                order.getId(),
                prepTotal,
                order.getPaidAt()
        );
        Instant estimated = order.getPaidAt().plusSeconds(queueWait + prepTotal);
        shopOrderRepository.updatePickupEstimate(
                order.getId(),
                prepTotal,
                estimated,
                Instant.now()
        );
        order.setPrepSecondsTotal(prepTotal);
        order.setEstimatedPickupAt(estimated);
    }

    /** 确认已取餐或支付后退单时，从网点制作队列中移除该订单。 */
    public void dequeueAfterStatusChange(long branchId, long orderId) {
        pickupQueueStore.dequeue(branchId, orderId);
    }
}
