package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "milktea.inventory")
public class InventoryProperties {

    /** Spring 6-arg cron：秒 分 时 日 月 周，默认每日 01:00:00 */
    private String dailyResetCron = "0 0 1 * * *";

    private String dailyResetZone = "Asia/Shanghai";

    private int lowStockThreshold = 5;

    public String getDailyResetCron() {
        return dailyResetCron;
    }

    public void setDailyResetCron(String dailyResetCron) {
        this.dailyResetCron = dailyResetCron;
    }

    public String getDailyResetZone() {
        return dailyResetZone;
    }

    public void setDailyResetZone(String dailyResetZone) {
        this.dailyResetZone = dailyResetZone;
    }

    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    public void setLowStockThreshold(int lowStockThreshold) {
        this.lowStockThreshold = lowStockThreshold;
    }
}
