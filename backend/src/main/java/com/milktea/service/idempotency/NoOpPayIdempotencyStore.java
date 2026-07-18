package com.milktea.service.idempotency;

import com.milktea.web.dto.PayResultDto;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 支付幂等 Redis 关闭时的兜底（与 {@link RedisPayIdempotencyStore} 互斥）。 */
@Component
@ConditionalOnProperty(prefix = "milktea.idempotency.redis", name = "enabled", havingValue = "false")
public class NoOpPayIdempotencyStore implements PayIdempotencyStore {

    @Override
    public PayIdempotencyBeginResult tryBegin(PayIdempotencyToken token) {
        return PayIdempotencyBeginResult.acquired();
    }

    @Override
    public void complete(PayIdempotencyToken token, PayResultDto result) {
        // no-op
    }

    @Override
    public void releaseOnFailure(PayIdempotencyToken token) {
        // no-op
    }
}
