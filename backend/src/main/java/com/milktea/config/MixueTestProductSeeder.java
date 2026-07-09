package com.milktea.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时幂等写入蜜雪冰城风格测试商品，并将全店 SKU 与各分店对齐（顾客端按分店 {@code branch_products} 展示）。
 */
@Component
public class MixueTestProductSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(MixueTestProductSeeder.class);

    private final MixueTestProductSeedService seedService;

    public MixueTestProductSeeder(MixueTestProductSeedService seedService) {
        this.seedService = seedService;
    }

    @Override
    public void run(ApplicationArguments args) {
        MixueTestProductSeedService.SeedResult result = seedService.seedAndSync();
        if (result.created() > 0 || result.enriched() > 0 || result.synced() > 0 || result.tagged() > 0
                || result.purged() > 0) {
            log.info("Mixue test catalog: purged {}, created {}, enriched {}, tagged {}, ensured branch rows for {} products",
                    result.purged(), result.created(), result.enriched(), result.tagged(), result.synced());
        }
    }
}
