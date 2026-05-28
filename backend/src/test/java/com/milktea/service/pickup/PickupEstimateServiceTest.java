package com.milktea.service.pickup;

import com.milktea.domain.Branch;
import com.milktea.domain.OrderItem;
import com.milktea.domain.ShopOrder;
import com.milktea.repository.ShopOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PickupEstimateServiceTest {

    @Mock
    private ProductPrepStore productPrepStore;
    @Mock
    private PickupQueueStore pickupQueueStore;
    @Mock
    private ShopOrderRepository shopOrderRepository;

    private PickupEstimateService service;

    @BeforeEach
    void setUp() {
        service = new PickupEstimateService(productPrepStore, pickupQueueStore, shopOrderRepository);
    }

    @Test
    void applyAfterPayment_skipsWhenEstimateAlreadySet() {
        ShopOrder order = preparingOrder(1L, 120, Instant.now().plusSeconds(300));
        when(shopOrderRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(order));

        service.applyAfterPayment(1L);

        verify(pickupQueueStore, never()).enqueueAndGetWaitSeconds(anyLong(), anyLong(), anyInt(), any());
        verify(shopOrderRepository, never()).updatePickupEstimate(anyLong(), anyInt(), any(), any());
    }

    @Test
    void applyAfterPayment_usesPersistedPrepTotalWithoutBatchRead() {
        ShopOrder order = preparingOrder(1L, 120, null);
        order.setPrepSecondsTotal(180);
        when(shopOrderRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(order));
        when(pickupQueueStore.enqueueAndGetWaitSeconds(eq(10L), eq(1L), eq(180), any())).thenReturn(60L);
        when(shopOrderRepository.updatePickupEstimate(eq(1L), eq(180), any(), any())).thenReturn(1);

        service.applyAfterPayment(1L);

        verify(productPrepStore, never()).getPrepSecondsBatch(any());
        verify(pickupQueueStore).enqueueAndGetWaitSeconds(eq(10L), eq(1L), eq(180), any());
    }

    @Test
    void applyAfterPayment_fallsBackToCalculateWhenPrepTotalMissing() {
        ShopOrder order = preparingOrder(1L, 120, null);
        order.setPrepSecondsTotal(null);
        OrderItem item = new OrderItem();
        item.setProductId(5L);
        item.setQuantity(2);
        order.getItems().add(item);
        when(shopOrderRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(order));
        when(productPrepStore.getPrepSecondsBatch(Set.of(5L))).thenReturn(Map.of(5L, 90));
        when(pickupQueueStore.enqueueAndGetWaitSeconds(eq(10L), eq(1L), eq(180), any())).thenReturn(0L);
        when(shopOrderRepository.updatePickupEstimate(eq(1L), eq(180), any(), any())).thenReturn(1);

        service.applyAfterPayment(1L);

        verify(productPrepStore).getPrepSecondsBatch(Set.of(5L));
    }

    @Test
    void applyAfterPayment_enqueuesThenReturnsWhenDbUpdateConflict() {
        ShopOrder order = preparingOrder(1L, 120, null);
        order.setPrepSecondsTotal(120);
        when(shopOrderRepository.findByIdWithDetails(1L)).thenReturn(Optional.of(order));
        when(pickupQueueStore.enqueueAndGetWaitSeconds(anyLong(), anyLong(), anyInt(), any())).thenReturn(0L);
        when(shopOrderRepository.updatePickupEstimate(anyLong(), anyInt(), any(), any())).thenReturn(0);

        service.applyAfterPayment(1L);

        verify(pickupQueueStore).enqueueAndGetWaitSeconds(anyLong(), anyLong(), anyInt(), any());
    }

    private static ShopOrder preparingOrder(long id, int prepSeconds, Instant estimatedPickupAt) {
        ShopOrder order = new ShopOrder();
        order.setId(id);
        order.setPaidAt(Instant.parse("2026-05-26T10:00:00Z"));
        order.setEstimatedPickupAt(estimatedPickupAt);
        Branch branch = new Branch();
        branch.setId(10L);
        order.setBranch(branch);
        order.setPrepSecondsTotal(prepSeconds);
        return order;
    }
}
