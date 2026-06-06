package com.milktea.service.idempotency;

import com.milktea.web.dto.PayResultDto;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NoOpPayIdempotencyStoreTest {

    private final NoOpPayIdempotencyStore store = new NoOpPayIdempotencyStore();

    @Test
    void tryBegin_alwaysAcquired() {
        var result = store.tryBegin(PayIdempotencyToken.pay(1L, 2L));
        assertThat(result.status()).isEqualTo(PayIdempotencyBeginResult.BeginStatus.ACQUIRED);
    }

    @Test
    void completeAndRelease_areNoOps() {
        store.complete(PayIdempotencyToken.pay(1L, 2L), new PayResultDto(2L, "NO", "PREPARING", false));
        store.releaseOnFailure(PayIdempotencyToken.pay(1L, 2L));
    }
}
