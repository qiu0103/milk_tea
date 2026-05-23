package com.milktea.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "milktea.order")
public class OrderProperties {

    /**
     * 待支付订单超过该时长仍未支付则自动取消（从创建时间起算）。
     */
    private Duration pendingPaymentTimeout = Duration.ofMinutes(15);

    /**
     * 支付完成后，用户可在此时间内发起退单（从 {@link com.milktea.domain.ShopOrder#getPaidAt} 起算）。
     */
    private Duration cancelAfterPayWindow = Duration.ofMinutes(3);

    /**
     * 管理端单次导入订单 CSV 最大数据行数（不含表头）。
     */
    private int importMaxRows = 2000;

    /**
     * 导入时每个数据库事务提交的订单数（同批内任意一单失败则整批回退，再对该批逐单重试以归因错误行）。
     */
    private int importBatchSize = 100;

    private Snowflake snowflake = new Snowflake();

    public Duration getPendingPaymentTimeout() {
        return pendingPaymentTimeout;
    }

    public void setPendingPaymentTimeout(Duration pendingPaymentTimeout) {
        this.pendingPaymentTimeout = pendingPaymentTimeout;
    }

    public Duration getCancelAfterPayWindow() {
        return cancelAfterPayWindow;
    }

    public void setCancelAfterPayWindow(Duration cancelAfterPayWindow) {
        this.cancelAfterPayWindow = cancelAfterPayWindow;
    }

    public int getImportMaxRows() {
        return importMaxRows;
    }

    public void setImportMaxRows(int importMaxRows) {
        this.importMaxRows = importMaxRows;
    }

    public int getImportBatchSize() {
        return importBatchSize;
    }

    public void setImportBatchSize(int importBatchSize) {
        this.importBatchSize = importBatchSize;
    }

    public Snowflake getSnowflake() {
        return snowflake;
    }

    public void setSnowflake(Snowflake snowflake) {
        this.snowflake = snowflake;
    }

    public static class Snowflake {
        /** 多实例部署时每 JVM 须配置不同 worker-id（0～31）。 */
        private int workerId = 0;

        public int getWorkerId() {
            return workerId;
        }

        public void setWorkerId(int workerId) {
            this.workerId = workerId;
        }
    }
}
