package com.milktea.service.idempotency;

public record PayIdempotencyToken(long userId, long orderId) {

    public static PayIdempotencyToken pay(long userId, long orderId) {
        return new PayIdempotencyToken(userId, orderId);
    }
}
