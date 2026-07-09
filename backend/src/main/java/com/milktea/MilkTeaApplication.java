package com.milktea;

import com.milktea.config.BranchSalesRankProperties;
import com.milktea.config.CartProperties;
import com.milktea.config.CouponProperties;
import com.milktea.config.IdempotencyProperties;
import com.milktea.config.LlmProperties;
import com.milktea.config.PaySideEffectProperties;
import com.milktea.config.PickupQueueProperties;
import com.milktea.config.PromoGiftProperties;
import com.milktea.config.InventoryProperties;
import com.milktea.config.OrderProperties;
import com.milktea.config.SmartOrderProperties;
import com.milktea.config.SmartOrderStatsProperties;
import com.milktea.config.UploadProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({UploadProperties.class, OrderProperties.class, InventoryProperties.class, BranchSalesRankProperties.class, PickupQueueProperties.class, LlmProperties.class, SmartOrderProperties.class, SmartOrderStatsProperties.class, CouponProperties.class, IdempotencyProperties.class, PaySideEffectProperties.class, CartProperties.class, PromoGiftProperties.class})
public class MilkTeaApplication {

    public static void main(String[] args) {
        SpringApplication.run(MilkTeaApplication.class, args);
    }
}
