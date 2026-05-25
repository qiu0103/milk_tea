package com.milktea.service.idempotency;

/**
 * 按订单绑定的支付幂等 Token：{@code pay:{userId}:{orderId}}。
 */
public record PayIdempotencyToken(String redisKey) {

    public static PayIdempotencyToken pay(String keyPrefix, Long userId, Long orderId) {
        String prefix = keyPrefix == null ? "" : keyPrefix;
        return new PayIdempotencyToken(prefix + "pay:" + userId + ":" + orderId);
    }
}
