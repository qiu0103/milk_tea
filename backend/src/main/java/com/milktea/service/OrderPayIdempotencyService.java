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
import org.springframework.stereotype.Service;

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

    public PayResultDto pay(AuthUser user, Long orderId, Long userCouponId) {
        if (!properties.isEnabled()) {
            return orderService.payCore(user, orderId, userCouponId);
        }
        PayIdempotencyToken token = PayIdempotencyToken.pay(user.id(), orderId);
        try {
            PayIdempotencyBeginResult begin = store.tryBegin(token);
            if (begin.status() == PayIdempotencyBeginResult.BeginStatus.COMPLETED) {
                //订单已经成功支付，返回支付结果。
                return begin.completed();
            }
            if (begin.status() == PayIdempotencyBeginResult.BeginStatus.PROCESSING) {
                //重复请求了，支付业务由第一次请求正在处理中
                throw ApiException.conflict("支付处理中，请稍后重试");
            }

            //执行支付业务
            PayResultDto result = orderService.payCore(user, orderId, userCouponId);
            store.complete(token, result);
            return result;
        } catch (RedisConnectionFailureException | QueryTimeoutException ex) {
            log.warn("Pay idempotency redis unavailable, fallback to db-only: orderId={}", orderId, ex);
            return orderService.payCore(user, orderId, userCouponId);
        } catch (RuntimeException ex) {
            //支付业务出现异常，删除key，可以重试支付业务
            store.releaseOnFailure(token);
            throw ex;
        }
    }
}
