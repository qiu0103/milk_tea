package com.milktea.service;

import com.milktea.domain.CartItemStatus;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.ShopOrder;
import com.milktea.repository.CartItemRepository;
import com.milktea.repository.ShopOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartPaymentSideEffectServiceTest {

    @Mock
    private ShopOrderRepository shopOrderRepository;

    @Mock
    private CartItemRepository cartItemRepository;

    private CartPaymentSideEffectService service;

    @BeforeEach
    void setUp() {
        service = new CartPaymentSideEffectService(shopOrderRepository, cartItemRepository);
    }

    @Test
    void markPaidIfOrderInPrepQueue_updatesWhenPreparing() {
        ShopOrder order = new ShopOrder();
        order.setId(10L);
        order.setStatus(OrderStatus.PREPARING);
        when(shopOrderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(cartItemRepository.updateCartItemsToPaidForOrder(eq(10L), eq(CartItemStatus.PAID), any()))
                .thenReturn(2);

        int updated = service.markPaidIfOrderInPrepQueue(10L);

        assertThat(updated).isEqualTo(2);
        verify(cartItemRepository).updateCartItemsToPaidForOrder(eq(10L), eq(CartItemStatus.PAID), any());
    }

    @Test
    void markPaidIfOrderInPrepQueue_skipsWhenCancelledAfterPay() {
        ShopOrder order = new ShopOrder();
        order.setId(11L);
        order.setStatus(OrderStatus.USER_CANCELLED_AFTER_PAY);
        when(shopOrderRepository.findById(11L)).thenReturn(Optional.of(order));

        int updated = service.markPaidIfOrderInPrepQueue(11L);

        assertThat(updated).isZero();
        verify(cartItemRepository, never()).updateCartItemsToPaidForOrder(any(), any(), any());
    }

    @Test
    void markPaidIfOrderInPrepQueue_skipsWhenOrderMissing() {
        when(shopOrderRepository.findById(99L)).thenReturn(Optional.empty());

        int updated = service.markPaidIfOrderInPrepQueue(99L);

        assertThat(updated).isZero();
        verify(cartItemRepository, never()).updateCartItemsToPaidForOrder(any(), any(), any());
    }
}
