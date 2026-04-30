package com.milktea.schedule;

import com.milktea.config.OrderProperties;
import com.milktea.service.OrderService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class PendingPaymentTimeoutScheduler {

    private final OrderService orderService;
    private final OrderProperties orderProperties;

    public PendingPaymentTimeoutScheduler(OrderService orderService, OrderProperties orderProperties) {
        this.orderService = orderService;
        this.orderProperties = orderProperties;
    }

    @Scheduled(fixedDelayString = "${milktea.order.cancel-task-interval-ms:60000}")
    public void cancelStalePendingOrders() {
        Instant deadline = Instant.now().minus(orderProperties.getPendingPaymentTimeout());
        orderService.cancelPendingPaymentOrdersCreatedBefore(deadline);
    }
}
