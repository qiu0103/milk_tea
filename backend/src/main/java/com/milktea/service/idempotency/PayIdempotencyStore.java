package com.milktea.service.idempotency;

import com.milktea.web.dto.PayResultDto;

public interface PayIdempotencyStore {

    PayIdempotencyBeginResult tryBegin(PayIdempotencyToken token);

    void complete(PayIdempotencyToken token, PayResultDto result);

    void releaseOnFailure(PayIdempotencyToken token);
}
