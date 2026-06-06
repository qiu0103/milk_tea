package com.milktea.service.coupon;

import com.milktea.config.CouponProperties;
import com.milktea.domain.UserCoupon;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 用户可用券短 TTL 内存缓存，降低订单详情 GET 的重复 DB 查询。
 */
@Component
public class EligibleCouponCache {

    private final CouponProperties properties;
    private final ConcurrentHashMap<Long, Entry> cache = new ConcurrentHashMap<>();

    public EligibleCouponCache(CouponProperties properties) {
        this.properties = properties;
    }

    public Optional<List<UserCoupon>> get(long userId) {
        if (properties.getEligibleCacheTtlSeconds() <= 0) {
            return Optional.empty();
        }
        Entry entry = cache.get(userId);
        if (entry == null || entry.expiresAtMs <= System.currentTimeMillis()) {
            if (entry != null) {
                cache.remove(userId, entry);
            }
            return Optional.empty();
        }
        return Optional.of(entry.coupons);
    }

    public void put(long userId, List<UserCoupon> coupons) {
        if (properties.getEligibleCacheTtlSeconds() <= 0) {
            return;
        }
        long ttlMs = properties.getEligibleCacheTtlSeconds() * 1000L;
        cache.put(userId, new Entry(List.copyOf(coupons), System.currentTimeMillis() + ttlMs));
    }

    public void invalidate(long userId) {
        cache.remove(userId);
    }

    private record Entry(List<UserCoupon> coupons, long expiresAtMs) {
    }
}
