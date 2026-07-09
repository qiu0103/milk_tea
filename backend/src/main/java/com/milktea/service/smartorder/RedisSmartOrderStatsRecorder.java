package com.milktea.service.smartorder;

import com.milktea.config.SmartOrderStatsProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

@Component
@ConditionalOnBean(StringRedisTemplate.class)
public class RedisSmartOrderStatsRecorder implements SmartOrderStatsRecorder {

    private static final Logger log = LoggerFactory.getLogger(RedisSmartOrderStatsRecorder.class);
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    private final SmartOrderStatsProperties properties;
    private final StringRedisTemplate redis;

    public RedisSmartOrderStatsRecorder(SmartOrderStatsProperties properties, StringRedisTemplate redis) {
        this.properties = properties;
        this.redis = redis;
    }

    @Override
    public void incrementDailyBranchCall(Long branchId) {
        if (!properties.isEnabled() || branchId == null) {
            return;
        }
        try {
            String key = dayKey(LocalDate.now(SHANGHAI));
            redis.opsForHash().increment(key, String.valueOf(branchId), 1L);
            redis.expire(key, Duration.ofDays(properties.getTtlDays()));
        } catch (Exception e) {
            log.warn("smart order stats redis increment failed branchId={}: {}", branchId, e.getMessage());
        }
    }

    @Override
    public Map<Long, Long> getDailyCountsByBranch(LocalDate date) {
        if (!properties.isEnabled()) {
            return Map.of();
        }
        try {
            Map<Object, Object> raw = redis.opsForHash().entries(dayKey(date));
            Map<Long, Long> result = new HashMap<>();
            for (Map.Entry<Object, Object> entry : raw.entrySet()) {
                try {
                    long branchId = Long.parseLong(entry.getKey().toString());
                    long count = Long.parseLong(entry.getValue().toString());
                    result.put(branchId, count);
                } catch (NumberFormatException ignored) {
                    log.warn("skip invalid smart order stats field: {}", entry.getKey());
                }
            }
            return result;
        } catch (Exception e) {
            log.warn("smart order stats redis read failed date={}: {}", date, e.getMessage());
            return Map.of();
        }
    }

    private String dayKey(LocalDate date) {
        return properties.getKeyPrefix() + "day:" + date;
    }
}
