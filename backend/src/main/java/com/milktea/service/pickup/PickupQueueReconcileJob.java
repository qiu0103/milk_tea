package com.milktea.service.pickup;

import com.milktea.config.PickupQueueProperties;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.ShopOrder;
import com.milktea.repository.ShopOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 定时对账：按 MySQL 中 {@code PREPARING} 订单重建各网点 Redis 制作队列。
 * <p>
 * 用于修复 Redis 与数据库不一致（如 Redis 故障、手动改库等）。
 */
@Component
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class PickupQueueReconcileJob {

    private static final Logger log = LoggerFactory.getLogger(PickupQueueReconcileJob.class);

    private final PickupQueueProperties properties;
    private final StringRedisTemplate redis;
    private final ShopOrderRepository shopOrderRepository;

    public PickupQueueReconcileJob(
            PickupQueueProperties properties,
            StringRedisTemplate redis,
            ShopOrderRepository shopOrderRepository
    ) {
        this.properties = properties;
        this.redis = redis;
        this.shopOrderRepository = shopOrderRepository;
    }

    /** 遍历有制作中订单的网点，逐个重建 Redis 队列。 */
    @Scheduled(cron = "${milktea.pickup.reconcile-cron:0 15 3 * * *}", zone = "${milktea.pickup.reconcile-zone:Asia/Shanghai}")
    @Transactional(readOnly = true)
    public void reconcile() {
        if (!properties.isReconcileEnabled()) {
            return;
        }
        try {
            List<Long> branchIds = shopOrderRepository.findDistinctBranchIdsWithActivePrepQueue();
            for (Long branchId : branchIds) {
                if (branchId == null) {
                    continue;
                }
                rebuildBranchQueue(branchId);
            }
        } catch (Exception ex) {
            log.warn("Pickup queue reconcile failed: {}", ex.getMessage());
        }
    }

    /** 清空网点队列后，按 {@code paid_at ASC} 重新入队并写入各单 {@code prep_seconds_total} 与 {@code wait_total}。 */
    private void rebuildBranchQueue(long branchId) {
        String queueKey = properties.branchQueueKey(branchId);
        String orderPrepKey = properties.getOrderPrepKey();
        String waitTotalKey = properties.branchWaitTotalKey(branchId);
        redis.delete(queueKey);
        List<ShopOrder> orders = shopOrderRepository.findPrepQueueOrdersByBranch(branchId);
        long sum = 0;
        for (ShopOrder order : orders) {
            if (order.getPrepSecondsTotal() == null || order.getPrepSecondsTotal() <= 0) {
                continue;
            }
            String oid = Long.toString(order.getId());
            redis.opsForList().rightPush(queueKey, oid);
            redis.opsForHash().put(orderPrepKey, oid, Integer.toString(order.getPrepSecondsTotal()));
            sum += order.getPrepSecondsTotal();
        }
        redis.opsForValue().set(waitTotalKey, Long.toString(sum));
    }
}
