package com.milktea.service.idempotency;

import com.milktea.web.dto.PayResultDto;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(RedisPayIdempotencyStore.class)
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
