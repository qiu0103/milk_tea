package com.milktea.service.idempotency;

import com.milktea.web.dto.PayResultDto;

public interface PayIdempotencyStore {

    //获取锁
    PayIdempotencyBeginResult tryBegin(PayIdempotencyToken token);

    //支付成功，刷新ttl为25h，并更新支付结果
    void complete(PayIdempotencyToken token, PayResultDto result);

    //支付业务出现异常
    void releaseOnFailure(PayIdempotencyToken token);
}
