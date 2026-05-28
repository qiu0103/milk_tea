package com.milktea.service.smartorder;

import com.milktea.config.SmartOrderProperties;
import com.milktea.web.error.ApiException;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 单实例内存滑动窗口限流：同一用户每分钟最多 N 次推荐请求。
 */
@Component
public class SmartOrderRateLimiter {

    private final SmartOrderProperties properties;
    private final Map<Long, Deque<Instant>> windows = new ConcurrentHashMap<>();

    public SmartOrderRateLimiter(SmartOrderProperties properties) {
        this.properties = properties;
    }

    public void check(Long userId) {
        int limit = properties.getRateLimitPerMinute();
        if (limit <= 0) {
            return;
        }
        Instant now = Instant.now();
        Instant cutoff = now.minusSeconds(60);
        Deque<Instant> deque = windows.computeIfAbsent(userId, k -> new ArrayDeque<>());
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst().isBefore(cutoff)) {
                deque.pollFirst();
            }
            if (deque.size() >= limit) {
                throw ApiException.tooManyRequests("智能推荐请求过于频繁，请稍后再试");
            }
            deque.addLast(now);
        }
    }
}
