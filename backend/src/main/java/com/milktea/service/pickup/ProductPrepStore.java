package com.milktea.service.pickup;

import java.util.Collection;
import java.util.Map;

/** 商品单杯制作时长读写，MySQL 为权威数据源，Redis Hash 为缓存/双写。 */
public interface ProductPrepStore {

    /** 获取商品单杯制作秒数，缺失或非法时默认 180 秒。 */
    int getPrepSeconds(long productId);

    /** 批量读取；返回 map 含所有请求的 productId，缺失 key 用默认值。 */
    Map<Long, Integer> getPrepSecondsBatch(Collection<Long> productIds);

    /** 更新制作秒数（商品保存时与 MySQL 双写）。 */
    void putPrepSeconds(long productId, int seconds);

    /** 商品软删时清除 Redis 缓存。 */
    void removePrepSeconds(long productId);
}
