package com.milktea.service.pickup;

import com.milktea.config.PickupQueueProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 基于 Redis List + Hash + wait_total counter 的网点制作队列。
 * <p>
 * List 存订单 ID 顺序，Hash 存各订单 {@code prep_seconds_total}，counter 维护队列制作秒数总和；入队/出队通过 Lua 保证原子性。
 * 与销量榜共用 Redis 开关（该开关会 Import RedisAutoConfiguration）。
 */
@Component
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class RedisPickupQueueStore implements PickupQueueStore {

    private static final Logger log = LoggerFactory.getLogger(RedisPickupQueueStore.class);

    private static final DefaultRedisScript<Long> ENQUEUE_SCRIPT = new DefaultRedisScript<>(
            """
                    local orderId = ARGV[1]
                    local prepTotal = tonumber(ARGV[2])
                    if redis.call('HEXISTS', KEYS[2], orderId) == 1 then
                      local wait = tonumber(redis.call('GET', KEYS[3]) or '0')
                      local selfPrep = tonumber(redis.call('HGET', KEYS[2], orderId) or '0')
                      return wait - selfPrep
                    end
                    local wait = tonumber(redis.call('GET', KEYS[3]) or '0')
                    redis.call('INCRBY', KEYS[3], prepTotal)
                    redis.call('RPUSH', KEYS[1], orderId)
                    redis.call('HSET', KEYS[2], orderId, prepTotal)
                    return wait
                    """,
            Long.class
    );

    private static final DefaultRedisScript<Long> DEQUEUE_SCRIPT = new DefaultRedisScript<>(
            """
                    local orderId = ARGV[1]
                    local prepRaw = redis.call('HGET', KEYS[2], orderId)
                    if not prepRaw then
                      return 0
                    end
                    local prepTotal = tonumber(prepRaw)
                    redis.call('LREM', KEYS[1], 0, orderId)
                    redis.call('HDEL', KEYS[2], orderId)
                    local newTotal = redis.call('DECRBY', KEYS[3], prepTotal)
                    if newTotal < 0 then
                      redis.call('SET', KEYS[3], '0')
                    end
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

    /** O(1) Lua 入队；异常时降级为 {@link PickupQueueWaitCalculator#sumAheadFromMysql}。 */
    @Override
    public long enqueueAndGetWaitSeconds(long branchId, long orderId, int prepSecondsTotal, java.time.Instant paidAt) {
        try {
            Long wait = redis.execute(
                    ENQUEUE_SCRIPT,
                    List.of(
                            properties.branchQueueKey(branchId),
                            properties.getOrderPrepKey(),
                            properties.branchWaitTotalKey(branchId)
                    ),
                    Long.toString(orderId),
                    Integer.toString(prepSecondsTotal)
            );
            return wait != null ? wait : 0L;
        } catch (Exception ex) {
            log.warn("Redis pickup enqueue failed for order {}: {}", orderId, ex.getMessage());
            return waitCalculator.sumAheadFromMysql(branchId, orderId, paidAt);
        }
    }

    /** O(1) Lua 从 List、Hash 与 counter 中移除订单；失败仅打日志，不影响主流程。 */
    @Override
    public void dequeue(long branchId, long orderId) {
        try {
            redis.execute(
                    DEQUEUE_SCRIPT,
                    List.of(
                            properties.branchQueueKey(branchId),
                            properties.getOrderPrepKey(),
                            properties.branchWaitTotalKey(branchId)
                    ),
                    Long.toString(orderId)
            );
        } catch (Exception ex) {
            log.warn("Redis pickup dequeue failed for order {}: {}", orderId, ex.getMessage());
        }
    }

    /** 批量出队：逐单复用 Lua 出队脚本，与 {@link #dequeue} 行为一致。 */
    @Override
    public void dequeueBatch(long branchId, List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return;
        }
        for (Long orderId : orderIds) {
            dequeue(branchId, orderId);
        }
    }
}
