package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "milktea.report.redis")
public class BranchSalesRankProperties {

    private boolean enabled = false;
    private String keyPrefix = "milktea:rank:branch:";
    private boolean fallbackToMysqlOnRead = false;
    private boolean warmUpOnStart = true;
    private TtlDays ttlDays = new TtlDays();
    private String reconcileCron = "0 30 2 * * *";
    private String reconcileZone = "Asia/Shanghai";
    private long payReconcileIntervalMs = 60000;
    private int payReconcileLookbackMinutes = 30;
    private int luaRetryMax = 2;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getKeyPrefix() {
        return keyPrefix;
    }

    public void setKeyPrefix(String keyPrefix) {
        this.keyPrefix = keyPrefix;
    }

    public boolean isFallbackToMysqlOnRead() {
        return fallbackToMysqlOnRead;
    }

    public void setFallbackToMysqlOnRead(boolean fallbackToMysqlOnRead) {
        this.fallbackToMysqlOnRead = fallbackToMysqlOnRead;
    }

    public boolean isWarmUpOnStart() {
        return warmUpOnStart;
    }

    public void setWarmUpOnStart(boolean warmUpOnStart) {
        this.warmUpOnStart = warmUpOnStart;
    }

    public TtlDays getTtlDays() {
        return ttlDays;
    }

    public void setTtlDays(TtlDays ttlDays) {
        this.ttlDays = ttlDays;
    }

    public String getReconcileCron() {
        return reconcileCron;
    }

    public void setReconcileCron(String reconcileCron) {
        this.reconcileCron = reconcileCron;
    }

    public String getReconcileZone() {
        return reconcileZone;
    }

    public void setReconcileZone(String reconcileZone) {
        this.reconcileZone = reconcileZone;
    }

    public long getPayReconcileIntervalMs() {
        return payReconcileIntervalMs;
    }

    public void setPayReconcileIntervalMs(long payReconcileIntervalMs) {
        this.payReconcileIntervalMs = payReconcileIntervalMs;
    }

    public int getPayReconcileLookbackMinutes() {
        return payReconcileLookbackMinutes;
    }

    public void setPayReconcileLookbackMinutes(int payReconcileLookbackMinutes) {
        this.payReconcileLookbackMinutes = payReconcileLookbackMinutes;
    }

    public Duration getPayReconcileLookback() {
        return Duration.ofMinutes(payReconcileLookbackMinutes);
    }

    public int getLuaRetryMax() {
        return luaRetryMax;
    }

    public void setLuaRetryMax(int luaRetryMax) {
        this.luaRetryMax = luaRetryMax;
    }

    public static class TtlDays {
        private int day = 90;
        private int week = 365;
        private int month = 730;

        public int getDay() {
            return day;
        }

        public void setDay(int day) {
            this.day = day;
        }

        public int getWeek() {
            return week;
        }

        public void setWeek(int week) {
            this.week = week;
        }

        public int getMonth() {
            return month;
        }

        public void setMonth(int month) {
            this.month = month;
        }
    }
}
