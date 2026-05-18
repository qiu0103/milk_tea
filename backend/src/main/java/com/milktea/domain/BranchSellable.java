package com.milktea.domain;

/** 分店维度是否可售；与全局 {@link ProductShelfStatus} 同时满足才可下单。 */
public enum BranchSellable {
    ONLINE,
    OFFLINE
}
