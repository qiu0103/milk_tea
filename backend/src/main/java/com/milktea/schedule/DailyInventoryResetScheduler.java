package com.milktea.schedule;

import com.milktea.service.OrderService;
import com.milktea.service.ProductInventoryService;
import com.milktea.web.dto.DailyInventoryResetResponse;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

//@Component
@RestController
@RequestMapping("/api/scheduled")
public class DailyInventoryResetScheduler {

    private final OrderService orderService;
    private final ProductInventoryService productInventoryService;

    /** 创建 DailyInventoryResetScheduler 实例。 */
    public DailyInventoryResetScheduler(
            OrderService orderService,
            ProductInventoryService productInventoryService
    ) {
        this.orderService = orderService;
        this.productInventoryService = productInventoryService;
    }

    /** 先关闭超时待支付订单并释放占用，再将可售库存对齐为每日配额（INV-S-03）。 */
//    @Scheduled(
//            cron = "${milktea.inventory.daily-reset-cron:0 0 1 * * *}",
//            zone = "${milktea.inventory.daily-reset-zone:Asia/Shanghai}"
//    )
    @GetMapping("/resetDailyInventory")
    public DailyInventoryResetResponse resetDailyInventory() {
        orderService.cancelStalePendingPaymentOrdersDueNow();
        productInventoryService.alignInventoryToDailyQuotaNow();
        /** 处理每日库存resetscheduler的 DailyInventoryResetResponse 逻辑。 */
        return new DailyInventoryResetResponse(true, "已关闭超时待支付订单并同步每日可售库存");
    }
}
