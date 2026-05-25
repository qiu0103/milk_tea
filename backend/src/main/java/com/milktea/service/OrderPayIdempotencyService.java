package com.milktea.service;

import com.milktea.config.IdempotencyProperties;
import com.milktea.security.AuthUser;
import com.milktea.service.idempotency.PayIdempotencyBeginResult;
import com.milktea.service.idempotency.PayIdempotencyStore;
import com.milktea.service.idempotency.PayIdempotencyToken;
import com.milktea.web.dto.PayResultDto;
import com.milktea.web.error.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.RedisSystemException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class OrderPayIdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(OrderPayIdempotencyService.class);

    private final IdempotencyProperties properties;
    private final PayIdempotencyStore store;
    private final OrderService orderService;

    public OrderPayIdempotencyService(
            IdempotencyProperties properties,
            PayIdempotencyStore store,
            OrderService orderService
    ) {
        this.properties = properties;
        this.store = store;
        this.orderService = orderService;
    }

    public PayResultDto pay(AuthUser user, Long orderId) {
        if (!properties.isEnabled()) {
            return orderService.payCore(user, orderId);
        }

        PayIdempotencyToken token = PayIdempotencyToken.pay(properties.getKeyPrefix(), user.id(), orderId);
        PayIdempotencyBeginResult begin;
        try {
            begin = store.tryBegin(token);
        } catch (RuntimeException ex) {
            if (isRedisUnavailable(ex)) {
                log.warn("Pay idempotency redis unavailable on begin, fallback: orderId={}", orderId, ex);
                return orderService.payCore(user, orderId);
            }
            throw ex;
        }

        if (begin instanceof PayIdempotencyBeginResult.Replay replay) {
            log.info("Pay idempotency replay: userId={}, orderId={}", user.id(), orderId);
            return replay.result();
        }
        if (begin instanceof PayIdempotencyBeginResult.InProgress) {
            throw ApiException.conflict("支付处理中，请稍后重试");
        }

        try {
            PayResultDto result = orderService.payCore(user, orderId);
            scheduleRedisCompletion(token, result);
            return result;
        } catch (RuntimeException ex) {
            if (isRedisUnavailable(ex)) {
                log.warn("Pay idempotency redis unavailable on pay, fallback: orderId={}", orderId, ex);
                return orderService.payCore(user, orderId);
            }
            scheduleRedisRelease(token);
            throw ex;
        }
    }

    private void scheduleRedisCompletion(PayIdempotencyToken token, PayResultDto result) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            store.complete(token, result);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                store.complete(token, result);
            }

            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    store.releaseOnFailure(token);
                }
            }
        });
    }

    private void scheduleRedisRelease(PayIdempotencyToken token) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            store.releaseOnFailure(token);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) {
                    store.releaseOnFailure(token);
                }
            }
        });
    }

    private static boolean isRedisUnavailable(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof RedisConnectionFailureException
                    || current instanceof RedisSystemException
                    || current instanceof QueryTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
