package com.milktea.service;

import com.milktea.domain.CartItemStatus;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.OrderStatuses;
import com.milktea.domain.ShopOrder;
import com.milktea.repository.CartItemRepository;
import com.milktea.repository.ShopOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class CartPaymentSideEffectService {

    private static final Logger log = LoggerFactory.getLogger(CartPaymentSideEffectService.class);

    private final ShopOrderRepository shopOrderRepository;
    private final CartItemRepository cartItemRepository;

    public CartPaymentSideEffectService(
            ShopOrderRepository shopOrderRepository,
            CartItemRepository cartItemRepository
    ) {
        this.shopOrderRepository = shopOrderRepository;
        this.cartItemRepository = cartItemRepository;
    }

    /**
     * 将订单关联购物车行标为 PAID；仅当订单仍处于已支付态（制作中/已取餐）时执行，避免退单后迟到任务误标。
     */
    @Transactional
    public int markPaidIfOrderInPrepQueue(Long orderId) {
        ShopOrder order = shopOrderRepository.findById(orderId).orElse(null);
        if (order == null || !OrderStatuses.isPaidLike(order.getStatus())) {
            return 0;
        }
        int updated = cartItemRepository.updateCartItemsToPaidForOrder(
                orderId, CartItemStatus.PAID, Instant.now());
        if (updated > 0) {
            log.info("Cart items marked PAID: orderId={}, updatedRows={}", orderId, updated);
        }
        return updated;
    }

    /** 补偿任务：已支付订单上仍为 PENDING_PAYMENT 的购物车行（批量上限 200）。 */
    @Transactional(readOnly = true)
    public List<Long> findOrderIdsNeedingCartPaidMark(int limit) {
        List<OrderStatus> paidLike = List.of(
                OrderStatus.PREPARING, OrderStatus.PICKED_UP, OrderStatus.PAID);
        return cartItemRepository.findOrderIdsWithPendingPaymentCartOnPaidOrders(
                CartItemStatus.PENDING_PAYMENT, paidLike, PageRequest.of(0, limit));
    }
}
