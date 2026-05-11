package com.milktea.schedule;

import com.milktea.service.OrderService;
import com.milktea.service.ProductInventoryService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class DailyInventoryResetScheduler {

    private final OrderService orderService;
    private final ProductInventoryService productInventoryService;

    public DailyInventoryResetScheduler(
            OrderService orderService,
            ProductInventoryService productInventoryService
    ) {
        this.orderService = orderService;
        this.productInventoryService = productInventoryService;
    }

    /** 先关闭超时待支付订单并释放占用，再将可售库存对齐为每日配额（INV-S-03）。 */
    @Scheduled(
            cron = "${milktea.inventory.daily-reset-cron:0 0 1 * * *}",
            zone = "${milktea.inventory.daily-reset-zone:Asia/Shanghai}"
    )
    public void resetDailyInventory() {
        orderService.cancelStalePendingPaymentOrdersDueNow();
        productInventoryService.alignInventoryToDailyQuotaNow();
    }
}
