package com.milktea.service.idempotency;

import com.milktea.web.dto.PayResultDto;

public sealed interface PayIdempotencyBeginResult {

    /** 占位成功，可执行业务。 */
    record Acquired() implements PayIdempotencyBeginResult {
    }

    /** 已有完成缓存，直接回放。 */
    record Replay(PayResultDto result) implements PayIdempotencyBeginResult {
    }

    /** 另一请求正在处理。 */
    record InProgress() implements PayIdempotencyBeginResult {
    }
}
