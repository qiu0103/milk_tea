package com.milktea.service.rank;

import com.milktea.config.BranchSalesRankProperties;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.ShopOrder;
import com.milktea.repository.ShopOrderRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@ConditionalOnProperty(prefix = "milktea.report.redis", name = "enabled", havingValue = "true")
public class BranchSalesRankSideEffectService {

    private static final List<OrderStatus> PAID_LIKE = List.of(
            OrderStatus.PREPARING, OrderStatus.PICKED_UP, OrderStatus.PAID);

    private final BranchSalesRankProperties properties;
    private final ShopOrderRepository shopOrderRepository;
    private final StringRedisTemplate redis;
    private final BranchSalesRankRedisWriter writer;

    public BranchSalesRankSideEffectService(
            BranchSalesRankProperties properties,
            ShopOrderRepository shopOrderRepository,
            StringRedisTemplate redis,
            BranchSalesRankRedisWriter writer
    ) {
        this.properties = properties;
        this.shopOrderRepository = shopOrderRepository;
        this.redis = redis;
        this.writer = writer;
    }

    @Transactional(readOnly = true)
    public List<BranchSalesRankOrderSnapshot> findSnapshotsNeedingPaidRankWrite(int limit) {
        Instant since = Instant.now().minus(properties.getPayReconcileLookback());
        List<ShopOrder> orders = shopOrderRepository.findRecentPaidLikeOrders(
                since, PAID_LIKE, PageRequest.of(0, limit));
        List<BranchSalesRankOrderSnapshot> result = new ArrayList<>();
        for (ShopOrder order : orders) {
            String evtKey = writer.eventKey(order.getId(), "PAID");
            if (!Boolean.TRUE.equals(redis.hasKey(evtKey))) {
                result.add(BranchSalesRankOrderSnapshot.from(order));
                if (result.size() >= limit) {
                    break;
                }
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<BranchSalesRankOrderSnapshot> findSnapshotsNeedingCancelledRankWrite(int limit) {
        Instant since = Instant.now().minus(properties.getPayReconcileLookback());
        List<ShopOrder> orders = shopOrderRepository.findRecentCancelledAfterPayOrders(
                since, PageRequest.of(0, limit));
        List<BranchSalesRankOrderSnapshot> result = new ArrayList<>();
        for (ShopOrder order : orders) {
            String evtKey = writer.eventKey(order.getId(), "CANCELLED");
            if (!Boolean.TRUE.equals(redis.hasKey(evtKey))) {
                result.add(BranchSalesRankOrderSnapshot.from(order));
                if (result.size() >= limit) {
                    break;
                }
            }
        }
        return result;
    }
}
