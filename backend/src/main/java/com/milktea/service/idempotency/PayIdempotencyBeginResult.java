package com.milktea.service.idempotency;

import com.milktea.web.dto.PayResultDto;

public record PayIdempotencyBeginResult(BeginStatus status, PayResultDto completed) {

    public enum BeginStatus {
        ACQUIRED,
        COMPLETED,
        PROCESSING
    }

    public static PayIdempotencyBeginResult acquired() {
        return new PayIdempotencyBeginResult(BeginStatus.ACQUIRED, null);
    }

    public static PayIdempotencyBeginResult completed(PayResultDto dto) {
        return new PayIdempotencyBeginResult(BeginStatus.COMPLETED, dto);
    }

    public static PayIdempotencyBeginResult processing() {
        return new PayIdempotencyBeginResult(BeginStatus.PROCESSING, null);
    }
}
