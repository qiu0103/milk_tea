package com.milktea.service.sms;

import com.milktea.config.SmsProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Component
@ConditionalOnProperty(prefix = "milktea.sms", name = "enabled", havingValue = "true", matchIfMissing = true)
public class RedisSmsCodeStore implements SmsCodeStore {

    private static final String PREFIX = "milktea:sms:login:";
    /** Redis 5.x 无 GETDEL，用 Lua 原子取删。 */
    private static final DefaultRedisScript<String> GET_AND_DELETE_SCRIPT = new DefaultRedisScript<>(
            "local v = redis.call('GET', KEYS[1]); if v then redis.call('DEL', KEYS[1]); end; return v;",
            String.class
    );

    private final StringRedisTemplate redis;
    private final SmsProperties properties;

    public RedisSmsCodeStore(StringRedisTemplate redis, SmsProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    @Override
    public void saveCode(String phone, String code, Duration ttl) {
        redis.opsForValue().set(codeKey(phone), code, ttl);
    }

    @Override
    public Optional<String> getAndDeleteCode(String phone) {
        String value = redis.execute(GET_AND_DELETE_SCRIPT, Collections.singletonList(codeKey(phone)));
        return Optional.ofNullable(value);
    }

    @Override
    public boolean tryAcquireSendSlot(String phone, Duration cooldown) {
        Boolean acquired = redis.opsForValue().setIfAbsent(sendKey(phone), "1", cooldown);
        return Boolean.TRUE.equals(acquired);
    }

    @Override
    public boolean incrementDailySendCount(String phone, int limit) {
        String key = dailyKey(phone);
        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redis.expire(key, secondsUntilEndOfDay(), TimeUnit.SECONDS);
        }
        return count != null && count <= limit;
    }

    @Override
    public int incrementFailCount(String phone, int maxFails, Duration lockTtl) {
        String key = failKey(phone);
        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redis.expire(key, lockTtl);
        }
        return count != null ? count.intValue() : maxFails;
    }

    @Override
    public void clearFailCount(String phone) {
        redis.delete(failKey(phone));
    }

    @Override
    public boolean isLocked(String phone) {
        String value = redis.opsForValue().get(failKey(phone));
        if (value == null) {
            return false;
        }
        try {
            return Integer.parseInt(value) >= properties.getMaxVerifyFails();
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static String codeKey(String phone) {
        return PREFIX + phone;
    }

    private static String sendKey(String phone) {
        return PREFIX + "send:" + phone;
    }

    private static String dailyKey(String phone) {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        return PREFIX + "daily:" + phone + ":" + date;
    }

    private static String failKey(String phone) {
        return PREFIX + "fail:" + phone;
    }

    private static long secondsUntilEndOfDay() {
        LocalDateTime end = LocalDate.now().plusDays(1).atStartOfDay();
        return Duration.between(LocalDateTime.now(), end).getSeconds() + 1;
    }
}
