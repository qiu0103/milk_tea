package com.milktea.service;

/**
 * 订单导入进度（解析完成后已知总单数，随后随批处理更新已处理单数）。
 */
public interface OrderImportProgressCallback {

    /** 处理totalsknown。 */
    default void onTotalsKnown(int totalOrderGroups) {
    }

    /** 处理进度。 */
    default void onProgress(int processedOrderGroups, int totalOrderGroups) {
    }
}
