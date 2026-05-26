package com.milktea.service;

import com.milktea.config.OrderProperties;
import com.milktea.util.SnowflakeIdGenerator;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Component
public class OrderNoGenerator {

    /** 与订单展示时区一致。 */
    private static final ZoneId ORDER_ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DATE_PART = DateTimeFormatter.ofPattern("yyyyMMdd");

    /** 上线后不可修改，否则可能产生重复 ID。 */
    private static final Instant EPOCH = Instant.parse("2024-01-01T00:00:00+08:00");

    /** 日期后 7 位：按 worker 分区，每实例约 31.25 万单/日内 suffix 不循环。 */
    private static final int MAX_WORKERS = 32;
    private static final long SUFFIX_SPACE_PER_WORKER = 10_000_000L / MAX_WORKERS;

    private final SnowflakeIdGenerator snowflake;
    private final long workerId;

    /** 创建 OrderNoGenerator 实例。 */
    public OrderNoGenerator(OrderProperties orderProperties) {
        this.workerId = orderProperties.getSnowflake().getWorkerId();
        this.snowflake = new SnowflakeIdGenerator(EPOCH, workerId);
    }

    /**
     * 格式：O + yyyyMMdd（8 位）+ 后缀（7 位，左补零），例如 O2026052315703680。
     * 后缀按 worker-id 划分区间，避免多实例对同一雪花 ID 取模后碰撞。
     */
    public String next() {
        String datePart = LocalDate.now(ORDER_ZONE).format(DATE_PART);
        long id = snowflake.nextId();
        long suffix = workerId * SUFFIX_SPACE_PER_WORKER + (id % SUFFIX_SPACE_PER_WORKER);
        return "O" + datePart + String.format("%07d", suffix);
    }
}
