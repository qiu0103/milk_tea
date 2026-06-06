package com.milktea.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时幂等写入蜜雪冰城风格测试优惠券。
 */
@Component
public class MixueTestCouponSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MixueTestCouponSeeder.class);

    private final MixueTestCouponSeedService seedService;

    public MixueTestCouponSeeder(MixueTestCouponSeedService seedService) {
        this.seedService = seedService;
    }

    @Override
    public void run(ApplicationArguments args) {
        int created = seedService.seed();
        if (created > 0) {
            log.info("Mixue test coupons: created {} coupon(s)", created);
        }
    }
}
