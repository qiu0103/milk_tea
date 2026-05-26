package com.milktea.service.pickup;

import com.milktea.domain.OrderItem;
import com.milktea.domain.ShopOrder;
import com.milktea.repository.ShopOrderRepository;
import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 支付成功后计算并持久化预估取餐时刻。
 * <p>
 * 公式：{@code estimated_pickup_at = paid_at + 前方排队制作秒数 + 本单制作秒数}。
 * 前方排队秒数由 {@link PickupQueueStore} 维护（Redis 优先，失败时回退 MySQL 聚合）。
 */
@Service
public class PickupEstimateService {

    private static final int DEFAULT_PREP_SECONDS = 180;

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
     * 汇总订单各明细的制作秒数（单杯时长 × 数量），时长来自 {@link ProductPrepStore} 批量接口。
     */
    public int calculatePrepSecondsTotal(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return 0;
        }
        Set<Long> productIds = items.stream().map(OrderItem::getProductId).collect(Collectors.toSet());
        Map<Long, Integer> prepMap = productPrepStore.getPrepSecondsBatch(productIds);
        int total = 0;
        for (OrderItem item : items) {
            int prep = prepMap.getOrDefault(item.getProductId(), DEFAULT_PREP_SECONDS);
            total += prep * item.getQuantity();
        }
        return total;
    }

    /**
     * 支付成功后入队并写入 {@code prep_seconds_total}、{@code estimated_pickup_at}。
     * 独立短事务，供 payCore commit 后调用；若已存在预估则跳过（幂等，避免重复入队）。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void applyAfterPayment(ShopOrder order) {
        ShopOrder fresh = shopOrderRepository.findById(order.getId()).orElseThrow();
        Hibernate.initialize(fresh.getItems());
        Hibernate.initialize(fresh.getBranch());
        if (fresh.getPaidAt() == null || fresh.getBranch() == null) {
            return;
        }
        if (fresh.getEstimatedPickupAt() != null) {
            return;
        }
        int prepTotal = resolvePrepTotal(fresh);
        long queueWait = pickupQueueStore.enqueueAndGetWaitSeconds(
                fresh.getBranch().getId(),
                fresh.getId(),
                prepTotal,
                fresh.getPaidAt()
        );
        Instant estimated = fresh.getPaidAt().plusSeconds(queueWait + prepTotal);
        int rows = shopOrderRepository.updatePickupEstimate(
                fresh.getId(),
                prepTotal,
                estimated,
                Instant.now()
        );
        if (rows == 0) {
            return;
        }
        order.setPrepSecondsTotal(prepTotal);
        order.setEstimatedPickupAt(estimated);
    }

    /** 确认已取餐或支付后退单时，从网点制作队列中移除该订单。 */
    public void dequeueAfterStatusChange(long branchId, long orderId) {
        pickupQueueStore.dequeue(branchId, orderId);
    }

    private int resolvePrepTotal(ShopOrder order) {
        if (order.getPrepSecondsTotal() != null && order.getPrepSecondsTotal() > 0) {
            return order.getPrepSecondsTotal();
        }
        return calculatePrepSecondsTotal(order.getItems());
    }
}
