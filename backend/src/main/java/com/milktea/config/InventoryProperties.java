package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "milktea.inventory")
public class InventoryProperties {

    /** Spring 6-arg cron：秒 分 时 日 月 周，默认每日 01:00:00 */
    private String dailyResetCron = "0 0 1 * * *";

    private String dailyResetZone = "Asia/Shanghai";

    private int lowStockThreshold = 5;

    /** 获取每日resetcron。 */
    public String getDailyResetCron() {
        return dailyResetCron;
    }

    /** 设置每日resetcron。 */
    public void setDailyResetCron(String dailyResetCron) {
        this.dailyResetCron = dailyResetCron;
    }

    /** 获取每日resetzone。 */
    public String getDailyResetZone() {
        return dailyResetZone;
    }

    /** 设置每日resetzone。 */
    public void setDailyResetZone(String dailyResetZone) {
        this.dailyResetZone = dailyResetZone;
    }

    /** 获取low库存threshold。 */
    public int getLowStockThreshold() {
        return lowStockThreshold;
    }

    /** 设置low库存threshold。 */
    public void setLowStockThreshold(int lowStockThreshold) {
        this.lowStockThreshold = lowStockThreshold;
    }
}
