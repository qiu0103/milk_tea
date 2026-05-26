package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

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
}
