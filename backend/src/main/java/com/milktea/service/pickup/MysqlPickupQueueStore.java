package com.milktea.service.pickup;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

/** 无 Redis 时的降级实现：入队等待秒数直接查 MySQL，出队为 no-op。 */
@Component
@ConditionalOnMissingBean(StringRedisTemplate.class)
public class MysqlPickupQueueStore implements PickupQueueStore {

    private final PickupQueueWaitCalculator waitCalculator;

    public MysqlPickupQueueStore(PickupQueueWaitCalculator waitCalculator) {
        this.waitCalculator = waitCalculator;
    }

    /** 不维护内存队列，仅按 MySQL 中更早支付的制作中订单聚合前方等待秒数。 */
    @Override
    public long enqueueAndGetWaitSeconds(long branchId, long orderId, int prepSecondsTotal, Instant paidAt) {
        return waitCalculator.sumAheadFromMysql(branchId, orderId, paidAt);
    }

    /** 无 Redis 队列可维护，出队为空操作。 */
    @Override
    public void dequeue(long branchId, long orderId) {
    }

    @Override
    public void dequeueBatch(long branchId, List<Long> orderIds) {
    }
}
