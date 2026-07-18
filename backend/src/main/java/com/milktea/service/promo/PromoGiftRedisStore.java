package com.milktea.service.promo;

import com.milktea.config.PromoGiftProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

/**
 * 赠券弹窗 Redis：当日频控 + 登录前 last_login_at 短缓存（读后删除）。
 * Redis 不可用时由 {@link PromoGiftService} 降级 MySQL 频控。
 */
@Component
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class PromoGiftRedisStore {

    private static final Logger log = LoggerFactory.getLogger(PromoGiftRedisStore.class);
    private static final DateTimeFormatter ISO_INSTANT = DateTimeFormatter.ISO_INSTANT;

    private final StringRedisTemplate redis;
    private final PromoGiftProperties properties;

    public PromoGiftRedisStore(StringRedisTemplate redis, PromoGiftProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    /** 登录成功前写入「更新前」的 last_login_at，供回流判定。 */
    public void cachePreviousLogin(long userId, Instant previousLastLogin) {
        try {
            String key = prevLoginKey(userId);
            String value = previousLastLogin == null ? "" : ISO_INSTANT.format(previousLastLogin);
            redis.opsForValue().set(key, value, properties.getCachePreviousLoginTtl());
        } catch (Exception e) {
            log.warn("promo prev-login cache write failed userId={}: {}", userId, e.getMessage());
        }
    }

    /**
     * 读取并删除上次登录缓存；缺失或空串表示 null（首次登录或缓存过期）。
     */
    public Instant consumePreviousLogin(long userId) {
        try {
            String key = prevLoginKey(userId);
            String raw = redis.opsForValue().get(key);
            redis.delete(key);
            if (raw == null || raw.isBlank()) {
                return null;
            }
            return Instant.from(ISO_INSTANT.parse(raw));
        } catch (Exception e) {
            log.warn("promo prev-login cache read failed userId={}: {}", userId, e.getMessage());
            return null;
        }
    }

    public boolean popupShownTodayInRedis(long userId, String dayKey) {
        try {
            return Boolean.TRUE.equals(redis.hasKey(popupKey(userId, dayKey)));
        } catch (Exception e) {
            log.warn("promo popup redis check failed userId={}: {}", userId, e.getMessage());
            return false;
        }
    }

    /** 标记当日已弹窗（R-10：返回 show=true 前写入） */
    public void markPopupShownToday(long userId, String dayKey) {
        try {
            Duration ttl = properties.getPopupRedisTtl();
            redis.opsForValue().set(popupKey(userId, dayKey), "1", ttl);
        } catch (Exception e) {
            log.warn("promo popup redis mark failed userId={}: {}", userId, e.getMessage());
        }
    }

    private String popupKey(long userId, String dayKey) {
        return properties.getPopupKeyPrefix() + userId + ":" + dayKey;
    }

    private String prevLoginKey(long userId) {
        return properties.getPrevLoginKeyPrefix() + userId;
    }
}
