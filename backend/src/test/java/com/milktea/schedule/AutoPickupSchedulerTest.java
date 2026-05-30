package com.milktea.schedule;

import com.milktea.config.PickupQueueProperties;
import com.milktea.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutoPickupSchedulerTest {

    @Mock
    private OrderService orderService;

    private PickupQueueProperties pickupQueueProperties;
    private AutoPickupScheduler scheduler;

    @BeforeEach
    void setUp() {
        pickupQueueProperties = new PickupQueueProperties();
        pickupQueueProperties.setAutoPickupGracePeriod(Duration.ofMinutes(5));
        pickupQueueProperties.setAutoPickupTaskIntervalMs(60_000);
        pickupQueueProperties.setAutoPickupInitialDelayMs(60_000);
        scheduler = new AutoPickupScheduler(orderService, pickupQueueProperties);
    }

    @Test
    void autoPickupExpiredOrders_callsServiceWithGracePeriod() {
        when(orderService.autoPickupExpiredOrders(Duration.ofMinutes(5))).thenReturn(0);

        scheduler.autoPickupExpiredOrders();

        verify(orderService).autoPickupExpiredOrders(Duration.ofMinutes(5));
    }

    @Test
    void autoPickupExpiredOrders_withUpdatedOrders_logsResult() {
        when(orderService.autoPickupExpiredOrders(Duration.ofMinutes(5))).thenReturn(5);

        scheduler.autoPickupExpiredOrders();

        verify(orderService).autoPickupExpiredOrders(Duration.ofMinutes(5));
    }

    @Test
    void autoPickupExpiredOrders_whenServiceThrowsException_logsError() {
        when(orderService.autoPickupExpiredOrders(Duration.ofMinutes(5)))
                .thenThrow(new RuntimeException("Database error"));

        scheduler.autoPickupExpiredOrders();

        verify(orderService).autoPickupExpiredOrders(Duration.ofMinutes(5));
    }

    @Test
    void autoPickupExpiredOrders_usesConfiguredGracePeriod() {
        pickupQueueProperties.setAutoPickupGracePeriod(Duration.ofMinutes(10));
        when(orderService.autoPickupExpiredOrders(Duration.ofMinutes(10))).thenReturn(0);

        scheduler.autoPickupExpiredOrders();

        verify(orderService).autoPickupExpiredOrders(Duration.ofMinutes(10));
    }
}
