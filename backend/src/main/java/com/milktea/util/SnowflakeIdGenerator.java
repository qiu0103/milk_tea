package com.milktea.util;

import java.time.Instant;

/**
 * 49 位定制雪花 ID：32 位秒级时间戳 + 5 位 worker + 12 位序列，十进制最多 15 位。
 */
public final class SnowflakeIdGenerator {

    private static final int WORKER_BITS = 5;
    private static final int SEQUENCE_BITS = 12;

    private static final long MAX_WORKER_ID = (1L << WORKER_BITS) - 1;
    private static final long MAX_SEQUENCE = (1L << SEQUENCE_BITS) - 1;

    private static final long WORKER_SHIFT = SEQUENCE_BITS;
    private static final long TIMESTAMP_SHIFT = WORKER_BITS + SEQUENCE_BITS;

    private final long epochSeconds;
    private final long workerId;

    private long lastTimestamp = -1L;
    private long sequence = 0L;

    /** 创建 SnowflakeIdGenerator 实例。 */
    public SnowflakeIdGenerator(Instant epoch, long workerId) {
        if (epoch == null) {
            /** 处理snowflakeIDgenerator的 IllegalArgumentException 逻辑。 */
            throw new IllegalArgumentException("epoch must not be null");
        }
        if (workerId < 0 || workerId > MAX_WORKER_ID) {
            /** 处理snowflakeIDgenerator的 IllegalArgumentException 逻辑。 */
            throw new IllegalArgumentException("workerId must be between 0 and " + MAX_WORKER_ID);
        }
        this.epochSeconds = epoch.getEpochSecond();
        this.workerId = workerId;
    }

    /** 生成下一个ID。 */
    public synchronized long nextId() {
        /** 处理snowflakeIDgenerator的 currentSecondsSinceEpoch 逻辑。 */
        long currentSeconds = currentSecondsSinceEpoch();
        if (currentSeconds < lastTimestamp) {
            /** 处理snowflakeIDgenerator的 IllegalStateException 逻辑。 */
            throw new IllegalStateException("Clock moved backwards, refusing to generate id");
        }
        if (currentSeconds == lastTimestamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            if (sequence == 0) {
                /** 处理snowflakeIDgenerator的 waitNextSecond 逻辑。 */
                currentSeconds = waitNextSecond(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }
        lastTimestamp = currentSeconds;
        return (currentSeconds << TIMESTAMP_SHIFT) | (workerId << WORKER_SHIFT) | sequence;
    }

    /** 处理snowflakeIDgenerator的 currentSecondsSinceEpoch 逻辑。 */
    private long currentSecondsSinceEpoch() {
        return Instant.now().getEpochSecond() - epochSeconds;
    }

    /** 处理snowflakeIDgenerator的 waitNextSecond 逻辑。 */
    private long waitNextSecond(long previousSeconds) {
        /** 处理snowflakeIDgenerator的 currentSecondsSinceEpoch 逻辑。 */
        long currentSeconds = currentSecondsSinceEpoch();
        while (currentSeconds <= previousSeconds) {
            /** 处理snowflakeIDgenerator的 currentSecondsSinceEpoch 逻辑。 */
            currentSeconds = currentSecondsSinceEpoch();
        }
        return currentSeconds;
    }
}
