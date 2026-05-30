package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** 预估取餐 Redis Key 前缀及对账定时任务配置。 */
@ConfigurationProperties(prefix = "milktea.pickup")
public class PickupQueueProperties {

    private String productPrepKey = "milktea:product:prep";
    private String branchQueueKeyPrefix = "milktea:branch:";
    private String branchQueueKeySuffix = ":queue";
    private String branchWaitTotalKeySuffix = ":wait_total";
    private String orderPrepKey = "milktea:order:prep";
    private boolean reconcileEnabled = true;
    private String reconcileCron = "0 15 3 * * *";
    private String reconcileZone = "Asia/Shanghai";

    /** 自动确认已取餐：超过预估取餐时间多少分钟后触发（默认 5 分钟）。 */
    private Duration autoPickupGracePeriod = Duration.ofMinutes(5);

    /** 自动取餐定时任务扫描间隔（毫秒，默认每分钟）。 */
    private long autoPickupTaskIntervalMs = 60_000;

    /** 自动取餐定时任务首次启动延迟（毫秒，默认 1 分钟）。 */
    private long autoPickupInitialDelayMs = 60_000;

    /** 自动取餐每批最大处理条数，防止锁超时。 */
    private int autoPickupBatchSize = 100;

    public String getProductPrepKey() {
        return productPrepKey;
    }

    public void setProductPrepKey(String productPrepKey) {
        this.productPrepKey = productPrepKey;
    }

    /** 网点待制作订单 List 的 Redis Key：{@code milktea:branch:{branchId}:queue}。 */
    public String branchQueueKey(long branchId) {
        return branchQueueKeyPrefix + branchId + branchQueueKeySuffix;
    }

    /** 网点队列制作秒数累计 counter：{@code milktea:branch:{branchId}:wait_total}。 */
    public String branchWaitTotalKey(long branchId) {
        return branchQueueKeyPrefix + branchId + branchWaitTotalKeySuffix;
    }

    public String getBranchQueueKeyPrefix() {
        return branchQueueKeyPrefix;
    }

    public void setBranchQueueKeyPrefix(String branchQueueKeyPrefix) {
        this.branchQueueKeyPrefix = branchQueueKeyPrefix;
    }

    public String getBranchQueueKeySuffix() {
        return branchQueueKeySuffix;
    }

    public void setBranchQueueKeySuffix(String branchQueueKeySuffix) {
        this.branchQueueKeySuffix = branchQueueKeySuffix;
    }

    public String getBranchWaitTotalKeySuffix() {
        return branchWaitTotalKeySuffix;
    }

    public void setBranchWaitTotalKeySuffix(String branchWaitTotalKeySuffix) {
        this.branchWaitTotalKeySuffix = branchWaitTotalKeySuffix;
    }

    public String getOrderPrepKey() {
        return orderPrepKey;
    }

    public void setOrderPrepKey(String orderPrepKey) {
        this.orderPrepKey = orderPrepKey;
    }

    public boolean isReconcileEnabled() {
        return reconcileEnabled;
    }

    public void setReconcileEnabled(boolean reconcileEnabled) {
        this.reconcileEnabled = reconcileEnabled;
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

    public Duration getAutoPickupGracePeriod() {
        return autoPickupGracePeriod;
    }

    public void setAutoPickupGracePeriod(Duration autoPickupGracePeriod) {
        this.autoPickupGracePeriod = autoPickupGracePeriod;
    }

    public long getAutoPickupTaskIntervalMs() {
        return autoPickupTaskIntervalMs;
    }

    public void setAutoPickupTaskIntervalMs(long autoPickupTaskIntervalMs) {
        this.autoPickupTaskIntervalMs = autoPickupTaskIntervalMs;
    }

    public long getAutoPickupInitialDelayMs() {
        return autoPickupInitialDelayMs;
    }

    public void setAutoPickupInitialDelayMs(long autoPickupInitialDelayMs) {
        this.autoPickupInitialDelayMs = autoPickupInitialDelayMs;
    }

    public int getAutoPickupBatchSize() {
        return autoPickupBatchSize;
    }

    public void setAutoPickupBatchSize(int autoPickupBatchSize) {
        this.autoPickupBatchSize = autoPickupBatchSize;
    }
}
