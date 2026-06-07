package com.milktea.service;

import com.milktea.config.PickupQueueProperties;
import com.milktea.domain.OrderStatus;
import com.milktea.repository.ShopOrderRepository;
import com.milktea.service.pickup.PickupEstimateService;
import com.milktea.web.dto.BranchOrderIdDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceAutoPickupTest {

    @Mock
    private ShopOrderRepository shopOrderRepository;

    @Mock
    private PickupEstimateService pickupEstimateService;

    private PickupQueueProperties pickupQueueProperties;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        pickupQueueProperties = new PickupQueueProperties();
        pickupQueueProperties.setAutoPickupBatchSize(100);

        orderService = new OrderService(
                shopOrderRepository,
                null, null, null, null, null, null, null, null, null, null,
                null, null, null, null, pickupEstimateService, null, pickupQueueProperties, null, null,
                r -> r.run(), null
        );
    }

    @Test
    void autoPickupExpiredOrders_noExpiredOrders_returnsZero() {
        when(shopOrderRepository.findAutoPickupableOrderIds(any(Instant.class), any(PageRequest.class)))
                .thenReturn(Collections.emptyList());

        int result = orderService.autoPickupExpiredOrders(Duration.ofMinutes(5));

        assertEquals(0, result);
        verify(shopOrderRepository, never()).markPickedUpIfPreparing(
                any(), any(), any(), any(), any());
    }

    @Test
    void autoPickupExpiredOrders_withExpiredOrders_updatesAndReturnsCount() {
        List<BranchOrderIdDto> expiredOrders = List.of(
                new BranchOrderIdDto(1L, 100L),
                new BranchOrderIdDto(2L, 100L),
                new BranchOrderIdDto(3L, 200L)
        );
        when(shopOrderRepository.findAutoPickupableOrderIds(any(Instant.class), any(PageRequest.class)))
                .thenReturn(expiredOrders);
        when(shopOrderRepository.markPickedUpIfPreparing(
                eq(1L), eq(100L), eq(OrderStatus.PICKED_UP), eq(OrderStatus.PREPARING), any(Instant.class)))
                .thenReturn(1);
        when(shopOrderRepository.markPickedUpIfPreparing(
                eq(2L), eq(100L), eq(OrderStatus.PICKED_UP), eq(OrderStatus.PREPARING), any(Instant.class)))
                .thenReturn(1);
        when(shopOrderRepository.markPickedUpIfPreparing(
                eq(3L), eq(200L), eq(OrderStatus.PICKED_UP), eq(OrderStatus.PREPARING), any(Instant.class)))
                .thenReturn(1);

        int result = orderService.autoPickupExpiredOrders(Duration.ofMinutes(5));

        assertEquals(3, result);
        verify(shopOrderRepository).markPickedUpIfPreparing(
                eq(1L), eq(100L), eq(OrderStatus.PICKED_UP), eq(OrderStatus.PREPARING), any(Instant.class));
        verify(shopOrderRepository).markPickedUpIfPreparing(
                eq(2L), eq(100L), eq(OrderStatus.PICKED_UP), eq(OrderStatus.PREPARING), any(Instant.class));
        verify(shopOrderRepository).markPickedUpIfPreparing(
                eq(3L), eq(200L), eq(OrderStatus.PICKED_UP), eq(OrderStatus.PREPARING), any(Instant.class));
    }

    @Test
    void autoPickupExpiredOrders_withAlreadyPickedUpOrder_skipsAndReturnsActualCount() {
        List<BranchOrderIdDto> expiredOrders = List.of(
                new BranchOrderIdDto(1L, 100L),
                new BranchOrderIdDto(2L, 100L)
        );
        when(shopOrderRepository.findAutoPickupableOrderIds(any(Instant.class), any(PageRequest.class)))
                .thenReturn(expiredOrders);
        when(shopOrderRepository.markPickedUpIfPreparing(
                eq(1L), eq(100L), eq(OrderStatus.PICKED_UP), eq(OrderStatus.PREPARING), any(Instant.class)))
                .thenReturn(1);
        when(shopOrderRepository.markPickedUpIfPreparing(
                eq(2L), eq(100L), eq(OrderStatus.PICKED_UP), eq(OrderStatus.PREPARING), any(Instant.class)))
                .thenReturn(0);

        int result = orderService.autoPickupExpiredOrders(Duration.ofMinutes(5));

        assertEquals(1, result);
    }

    @Test
    void autoPickupExpiredOrders_respectsBatchSize() {
        List<BranchOrderIdDto> expiredOrders = List.of(new BranchOrderIdDto(1L, 100L));
        when(shopOrderRepository.findAutoPickupableOrderIds(any(Instant.class), eq(PageRequest.of(0, 100))))
                .thenReturn(expiredOrders);
        when(shopOrderRepository.markPickedUpIfPreparing(any(), any(), any(), any(), any()))
                .thenReturn(1);

        orderService.autoPickupExpiredOrders(Duration.ofMinutes(5));

        verify(shopOrderRepository).findAutoPickupableOrderIds(any(Instant.class), eq(PageRequest.of(0, 100)));
    }

    @Test
    void autoPickupExpiredOrders_usesCustomGracePeriod() {
        when(shopOrderRepository.findAutoPickupableOrderIds(any(Instant.class), any(PageRequest.class)))
                .thenReturn(Collections.emptyList());

        orderService.autoPickupExpiredOrders(Duration.ofMinutes(10));

        verify(shopOrderRepository).findAutoPickupableOrderIds(any(Instant.class), any(PageRequest.class));
    }
}
