package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "milktea.report.redis")
public class BranchSalesRankProperties {

    private boolean enabled = false;
    private String keyPrefix = "milktea:rank:branch:";
    private boolean fallbackToMysqlOnRead = false;
    private boolean warmUpOnStart = true;
    /** 处理门店销量排行properties的 TtlDays 逻辑。 */
    private TtlDays ttlDays = new TtlDays();
    private String reconcileCron = "0 30 2 * * *";
    private String reconcileZone = "Asia/Shanghai";

    /** 判断是否启用状态。 */
    public boolean isEnabled() {
        return enabled;
    }

    /** 设置启用状态。 */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /** 获取keyprefix。 */
    public String getKeyPrefix() {
        return keyPrefix;
    }

    /** 设置keyprefix。 */
    public void setKeyPrefix(String keyPrefix) {
        this.keyPrefix = keyPrefix;
    }

    /** 判断是否fallbackmysqlonread。 */
    public boolean isFallbackToMysqlOnRead() {
        return fallbackToMysqlOnRead;
    }

    /** 设置fallbackmysqlonread。 */
    public void setFallbackToMysqlOnRead(boolean fallbackToMysqlOnRead) {
        this.fallbackToMysqlOnRead = fallbackToMysqlOnRead;
    }

    /** 判断是否warmuponstart。 */
    public boolean isWarmUpOnStart() {
        return warmUpOnStart;
    }

    /** 设置warmuponstart。 */
    public void setWarmUpOnStart(boolean warmUpOnStart) {
        this.warmUpOnStart = warmUpOnStart;
    }

    /** 获取ttldays。 */
    public TtlDays getTtlDays() {
        return ttlDays;
    }

    /** 设置ttldays。 */
    public void setTtlDays(TtlDays ttlDays) {
        this.ttlDays = ttlDays;
    }

    /** 获取reconcilecron。 */
    public String getReconcileCron() {
        return reconcileCron;
    }

    /** 设置reconcilecron。 */
    public void setReconcileCron(String reconcileCron) {
        this.reconcileCron = reconcileCron;
    }

    /** 获取reconcilezone。 */
    public String getReconcileZone() {
        return reconcileZone;
    }

    /** 设置reconcilezone。 */
    public void setReconcileZone(String reconcileZone) {
        this.reconcileZone = reconcileZone;
    }

    public static class TtlDays {
        private int day = 90;
        private int week = 365;
        private int month = 730;

        /** 获取day。 */
        public int getDay() {
            return day;
        }

        /** 设置day。 */
        public void setDay(int day) {
            this.day = day;
        }

        /** 获取week。 */
        public int getWeek() {
            return week;
        }

        /** 设置week。 */
        public void setWeek(int week) {
            this.week = week;
        }

        /** 获取月份。 */
        public int getMonth() {
            return month;
        }

        /** 设置月份。 */
        public void setMonth(int month) {
            this.month = month;
        }
    }
}
