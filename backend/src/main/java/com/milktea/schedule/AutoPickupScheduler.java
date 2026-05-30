package com.milktea.schedule;

import com.milktea.config.PickupQueueProperties;
import com.milktea.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 自动确认已取餐定时任务。
 * <p>
 * 每分钟扫描一次 PREPARING 状态的订单，将预估取餐时间已超时（超过宽限期）的订单
 * 自动标记为已取餐（PICKED_UP），并从 Redis 制作队列中移除。
 * <p>
 * 触发条件：
 * <ul>
 *   <li>订单状态为 PREPARING</li>
 *   <li>estimatedPickupAt 已写入（非历史空值）</li>
 *   <li>当前时间 ≥ estimatedPickupAt + gracePeriod（默认 5 分钟）</li>
 *   <li>订单未被手动标记为 PICKED_UP</li>
 * </ul>
 *
 * @see OrderService#autoPickupExpiredOrders(java.time.Duration)
 */
@Component
@ConditionalOnProperty(name = "milktea.pickup.auto-pickup-enabled", havingValue = "true", matchIfMissing = true)
public class AutoPickupScheduler {

    private static final Logger log = LoggerFactory.getLogger(AutoPickupScheduler.class);

    private final OrderService orderService;
    private final PickupQueueProperties pickupQueueProperties;

    public AutoPickupScheduler(
            OrderService orderService,
            PickupQueueProperties pickupQueueProperties
    ) {
        this.orderService = orderService;
        this.pickupQueueProperties = pickupQueueProperties;
    }

    /**
     * 执行自动取餐任务。
     * <p>
     * fixedDelay：上次执行完成后间隔 fixedDelayMs 再执行下一次
     * initialDelay：应用启动后延迟 initialDelayMs 再开始第一次执行
     */
    @Scheduled(
            fixedDelayString = "${milktea.pickup.auto-pickup-task-interval-ms:60000}",
            initialDelayString = "${milktea.pickup.auto-pickup-initial-delay-ms:60000}"
    )
    public void autoPickupExpiredOrders() {
        long startTime = System.currentTimeMillis();
        try {
            int count = orderService.autoPickupExpiredOrders(pickupQueueProperties.getAutoPickupGracePeriod());
            long elapsed = System.currentTimeMillis() - startTime;
            if (count > 0) {
                log.info("Auto-pickup executed: {} orders updated, elapsed {}ms", count, elapsed);
            }
        } catch (Exception ex) {
            log.error("Auto-pickup task failed", ex);
        }
    }
}
