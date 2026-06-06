package com.milktea.service.coupon;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * 订单优惠券结算耗时与冲突计数，供 Micrometer / Actuator 采集。
 */
@Component
public class CouponSettlementMetrics {

    private final Timer listEligibleTimer;
    private final Timer payTransactionTimer;
    private final MeterRegistry meterRegistry;

    public CouponSettlementMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.listEligibleTimer = Timer.builder("coupon.list_eligible.duration")
                .description("查询用户可用券耗时")
                .register(meterRegistry);
        this.payTransactionTimer = Timer.builder("coupon.pay_transaction.duration")
                .description("带券支付主事务耗时")
                .register(meterRegistry);
    }

    public <T> T recordListEligible(java.util.function.Supplier<T> action) {
        return listEligibleTimer.record(action);
    }

    public <T> T recordPayTransaction(java.util.function.Supplier<T> action) {
        return payTransactionTimer.record(action);
    }

    public void incrementPayWithCoupon() {
        meterRegistry.counter("coupon.pay_with_coupon.total").increment();
    }

    public void incrementPayCouponConflict() {
        meterRegistry.counter("coupon.pay_coupon_conflict.total").increment();
    }
}
