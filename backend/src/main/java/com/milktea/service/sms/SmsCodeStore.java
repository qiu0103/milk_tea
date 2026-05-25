package com.milktea.service.sms;

import java.time.Duration;
import java.util.Optional;

public interface SmsCodeStore {

    void saveCode(String phone, String code, Duration ttl);

    Optional<String> getAndDeleteCode(String phone);

    boolean tryAcquireSendSlot(String phone, Duration cooldown);

    boolean incrementDailySendCount(String phone, int limit);

    int incrementFailCount(String phone, int maxFails, Duration lockTtl);

    void clearFailCount(String phone);

    boolean isLocked(String phone);
}
