package com.milktea.service.pickup;

import com.milktea.config.PickupQueueProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 基于 Redis List + Hash 的网点制作队列。
 * <p>
 * List 存订单 ID 顺序，Hash 存各订单 {@code prep_seconds_total}；入队/出队通过 Lua 保证原子性。
 */
@Component
@ConditionalOnBean(StringRedisTemplate.class)
public class RedisPickupQueueStore implements PickupQueueStore {

    private static final Logger log = LoggerFactory.getLogger(RedisPickupQueueStore.class);

    private static final DefaultRedisScript<Long> ENQUEUE_SCRIPT = new DefaultRedisScript<>(
            """
                    local queueKey = KEYS[1]
                    local orderPrepKey = KEYS[2]
                    local orderId = ARGV[1]
                    local prepTotal = tonumber(ARGV[2])
                    local wait = 0
                    local len = redis.call('LLEN', queueKey)
                    for i = 0, len - 1 do
                      local oid = redis.call('LINDEX', queueKey, i)
                      local prep = redis.call('HGET', orderPrepKey, oid)
                      if prep then
                        wait = wait + tonumber(prep)
                      end
                    end
                    redis.call('RPUSH', queueKey, orderId)
                    redis.call('HSET', orderPrepKey, orderId, prepTotal)
                    return wait
                    """,
            Long.class
    );

    private static final DefaultRedisScript<Long> DEQUEUE_SCRIPT = new DefaultRedisScript<>(
            """
                    local queueKey = KEYS[1]
                    local orderPrepKey = KEYS[2]
                    local orderId = ARGV[1]
                    redis.call('LREM', queueKey, 0, orderId)
                    redis.call('HDEL', orderPrepKey, orderId)
                    return 1
                    """,
            Long.class
    );

    private final PickupQueueProperties properties;
    private final StringRedisTemplate redis;
    private final PickupQueueWaitCalculator waitCalculator;

    public RedisPickupQueueStore(
            PickupQueueProperties properties,
            StringRedisTemplate redis,
            PickupQueueWaitCalculator waitCalculator
    ) {
        this.properties = properties;
        this.redis = redis;
        this.waitCalculator = waitCalculator;
    }

    /** Lua 入队；异常时降级为 {@link PickupQueueWaitCalculator#sumAheadFromMysql}。 */
    @Override
    public long enqueueAndGetWaitSeconds(long branchId, long orderId, int prepSecondsTotal, java.time.Instant paidAt) {
        try {
            Long wait = redis.execute(
                    ENQUEUE_SCRIPT,
                    List.of(properties.branchQueueKey(branchId), properties.getOrderPrepKey()),
                    Long.toString(orderId),
                    Integer.toString(prepSecondsTotal)
            );
            return wait != null ? wait : 0L;
        } catch (Exception ex) {
            log.warn("Redis pickup enqueue failed for order {}: {}", orderId, ex.getMessage());
            return waitCalculator.sumAheadFromMysql(branchId, orderId, paidAt);
        }
    }

    /** Lua 从 List 与 Hash 中移除订单；失败仅打日志，不影响主流程。 */
    @Override
    public void dequeue(long branchId, long orderId) {
        try {
            redis.execute(
                    DEQUEUE_SCRIPT,
                    List.of(properties.branchQueueKey(branchId), properties.getOrderPrepKey()),
                    Long.toString(orderId)
            );
        } catch (Exception ex) {
            log.warn("Redis pickup dequeue failed for order {}: {}", orderId, ex.getMessage());
        }
    }
}
