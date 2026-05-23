package com.milktea.service;

import com.milktea.config.OrderProperties;
import com.milktea.util.SnowflakeIdGenerator;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class OrderNoGenerator {

    /** 上线后不可修改，否则可能产生重复 ID。 */
    private static final Instant EPOCH = Instant.parse("2024-01-01T00:00:00+08:00");

    private final SnowflakeIdGenerator snowflake;

    public OrderNoGenerator(OrderProperties orderProperties) {
        this.snowflake = new SnowflakeIdGenerator(EPOCH, orderProperties.getSnowflake().getWorkerId());
    }

    public String next() {
        long id = snowflake.nextId();
        return "O" + String.format("%015d", id);
    }
}
