package com.milktea.schedule;

import com.milktea.service.CartPaymentSideEffectService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CartPayReconcileScheduler {

    private static final Logger log = LoggerFactory.getLogger(CartPayReconcileScheduler.class);
    private static final int BATCH_LIMIT = 200;

    private final CartPaymentSideEffectService cartPaymentSideEffectService;

    public CartPayReconcileScheduler(CartPaymentSideEffectService cartPaymentSideEffectService) {
        this.cartPaymentSideEffectService = cartPaymentSideEffectService;
    }

    @Scheduled(fixedDelayString = "${milktea.cart.pay-reconcile-interval-ms:10000}")
    public void reconcilePendingPaymentCartRows() {
        List<Long> orderIds = cartPaymentSideEffectService.findOrderIdsNeedingCartPaidMark(BATCH_LIMIT);
        if (orderIds.isEmpty()) {
            return;
        }
        log.info("Cart pay reconcile: {} order(s) with pending-payment cart rows", orderIds.size());
        for (Long orderId : orderIds) {
            try {
                cartPaymentSideEffectService.markPaidIfOrderInPrepQueue(orderId);
            } catch (Exception ex) {
                log.warn("Cart pay reconcile failed: orderId={}", orderId, ex);
            }
        }
    }
}
