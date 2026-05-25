package com.milktea.service.idempotency;

import com.milktea.web.dto.PayResultDto;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "milktea.idempotency.redis", name = "enabled", havingValue = "false")
public class NoOpPayIdempotencyStore implements PayIdempotencyStore {

    @Override
    public PayIdempotencyBeginResult tryBegin(PayIdempotencyToken token) {
        return new PayIdempotencyBeginResult.Acquired();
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
