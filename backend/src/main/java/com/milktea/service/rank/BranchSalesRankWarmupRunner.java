package com.milktea.service.rank;

import com.milktea.config.BranchSalesRankProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class BranchSalesRankWarmupRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BranchSalesRankWarmupRunner.class);

    private final BranchSalesRankProperties properties;
    private final BranchSalesRankRebuilder rebuilder;

    /** 创建 BranchSalesRankWarmupRunner 实例。 */
    public BranchSalesRankWarmupRunner(
            BranchSalesRankProperties properties,
            BranchSalesRankRebuilder rebuilder
    ) {
        this.properties = properties;
        this.rebuilder = rebuilder;
    }

    /** 执行门店销量排行预热runner。 */
    @Override
    public void run(ApplicationArguments args) {
        if (!properties.isWarmUpOnStart()) {
            return;
        }
        try {
            rebuilder.rebuildCurrentAll();
            log.info("Branch sales rank Redis warm-up completed");
        } catch (Exception ex) {
            log.warn("Branch sales rank Redis warm-up failed: {}", ex.getMessage());
        }
    }
}
