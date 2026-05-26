package com.milktea.schedule;

import com.milktea.service.OrderService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class PendingPaymentTimeoutScheduler {

    private final OrderService orderService;

    /** 创建 PendingPaymentTimeoutScheduler 实例。 */
    public PendingPaymentTimeoutScheduler(OrderService orderService) {
        this.orderService = orderService;
    }

    /** 取消stale待处理orders。 */
    @Scheduled(fixedDelayString = "${milktea.order.cancel-task-interval-ms:60000}")
    public void cancelStalePendingOrders() {
        orderService.cancelStalePendingPaymentOrdersDueNow();
    }
}
