package com.milktea.repository;

import com.milktea.domain.OrderCancelReason;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.ShopOrder;
import com.milktea.web.dto.BranchOrderIdDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {

    List<ShopOrder> findByUserIdAndStatusAndPaidAtGreaterThanEqualAndPaidAtLessThan(
            Long userId,
            OrderStatus status,
            Instant paidFromInclusive,
            Instant paidToExclusive
    );

    @Query("""
            SELECT o FROM ShopOrder o
            WHERE o.userId = :userId
              AND o.status IN :statuses
              AND o.paidAt >= :paidFrom
              AND o.paidAt < :paidTo
            """)
    List<ShopOrder> findByUserIdAndStatusInAndPaidAtRange(
            @Param("userId") Long userId,
            @Param("statuses") Collection<OrderStatus> statuses,
            @Param("paidFrom") Instant paidFromInclusive,
            @Param("paidTo") Instant paidToExclusive
    );

    List<ShopOrder> findAllByStatusAndCreatedAtBefore(OrderStatus status, Instant createdBefore);

    Page<ShopOrder> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Optional<ShopOrder> findByIdAndUserId(Long id, Long userId);

    @Query("""
            SELECT o FROM ShopOrder o
            LEFT JOIN FETCH o.items
            LEFT JOIN FETCH o.branch
            WHERE o.id = :id
            """)
    Optional<ShopOrder> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT o FROM ShopOrder o
            LEFT JOIN FETCH o.items
            LEFT JOIN FETCH o.branch
            WHERE o.id = :id AND o.userId = :userId
            """)
    Optional<ShopOrder> findByIdAndUserIdWithDetails(@Param("id") Long id, @Param("userId") Long userId);

    @Query("""
            SELECT DISTINCT o FROM ShopOrder o
            LEFT JOIN FETCH o.items
            LEFT JOIN FETCH o.branch
            WHERE o.status = :status AND o.createdAt < :createdBefore
            """)
    List<ShopOrder> findAllByStatusAndCreatedAtBeforeWithDetails(
            @Param("status") OrderStatus status,
            @Param("createdBefore") Instant createdBefore
    );

    Optional<ShopOrder> findByOrderNo(String orderNo);

    Page<ShopOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<ShopOrder> findAllByBranch_IdOrderByCreatedAtDesc(Long branchId, Pageable pageable);

    /** 仅当仍为待支付时置为制作中，用于支付幂等与并发下最多成功一次。 */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ShopOrder o
            SET o.status = :preparing,
                o.paidAt = :paidAt,
                o.updatedAt = :updatedAt
            WHERE o.id = :id AND o.userId = :userId AND o.status = :pending
            """)
    int markPreparingIfStillPending(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("pending") OrderStatus pending,
            @Param("preparing") OrderStatus preparing,
            @Param("paidAt") Instant paidAt,
            @Param("updatedAt") Instant updatedAt
    );

    /**
     * 待支付 → 制作中，同时固化券后金额快照（支付幂等：仅仍为待支付时成功一次）。
     * total_amount 同步为 payable_amount，兼容排行榜等旧逻辑。
     */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ShopOrder o
            SET o.status = :preparing,
                o.paidAt = :paidAt,
                o.updatedAt = :updatedAt,
                o.subtotalAmount = :subtotal,
                o.couponDiscountAmount = :discount,
                o.payableAmount = :payable,
                o.userCouponId = :userCouponId,
                o.totalAmount = :payable
            WHERE o.id = :id AND o.userId = :userId AND o.status = :pending
            """)
    int markPreparingWithPricingIfStillPending(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("pending") OrderStatus pending,
            @Param("preparing") OrderStatus preparing,
            @Param("paidAt") Instant paidAt,
            @Param("updatedAt") Instant updatedAt,
            @Param("subtotal") BigDecimal subtotal,
            @Param("discount") BigDecimal discount,
            @Param("payable") BigDecimal payable,
            @Param("userCouponId") Long userCouponId
    );

    /** 支付入队后持久化本单制作秒数快照与预估取餐时刻（仅当尚未写入预估时）。 */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ShopOrder o
            SET o.prepSecondsTotal = :prepTotal,
                o.estimatedPickupAt = :estimatedPickupAt,
                o.updatedAt = :updatedAt
            WHERE o.id = :id AND o.estimatedPickupAt IS NULL
            """)
    int updatePickupEstimate(
            @Param("id") Long id,
            @Param("prepTotal") int prepTotal,
            @Param("estimatedPickupAt") Instant estimatedPickupAt,
            @Param("updatedAt") Instant updatedAt
    );

    /** 仅当仍为制作中时置为已取餐。 */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ShopOrder o
            SET o.status = :pickedUp,
                o.pickedUpAt = :now,
                o.updatedAt = :now
            WHERE o.id = :id AND o.branch.id = :branchId AND o.status = :preparing
            """)
    int markPickedUpIfPreparing(
            @Param("id") Long id,
            @Param("branchId") Long branchId,
            @Param("pickedUp") OrderStatus pickedUp,
            @Param("preparing") OrderStatus preparing,
            @Param("now") Instant now
    );

    /** 仅当仍为制作中时置为支付后用户退单终态。 */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ShopOrder o
            SET o.status = :cancelled,
                o.cancelledAt = :cancelledAt,
                o.cancelReason = :cancelReason,
                o.updatedAt = :updatedAt
            WHERE o.id = :id AND o.userId = :userId AND o.status = :preparing
            """)
    int markUserCancelledAfterPayIfStillInPrepQueue(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("preparing") OrderStatus preparing,
            @Param("cancelled") OrderStatus cancelled,
            @Param("cancelledAt") Instant cancelledAt,
            @Param("cancelReason") OrderCancelReason cancelReason,
            @Param("updatedAt") Instant updatedAt
    );

    /** 同网点、支付早于本单的制作中订单，累加 {@code prep_seconds_total}（Redis 降级用）。 */
    @Query(value = """
            SELECT COALESCE(SUM(o.prep_seconds_total), 0)
            FROM orders o
            WHERE o.branch_id = :branchId
              AND o.status = 'PREPARING'
              AND o.paid_at IS NOT NULL
              AND o.paid_at < :paidAt
              AND o.id <> :orderId
            """, nativeQuery = true)
    Long sumPrepSecondsAheadInQueue(
            @Param("branchId") Long branchId,
            @Param("orderId") Long orderId,
            @Param("paidAt") Instant paidAt
    );

    /** 存在制作中订单的网点 ID 列表（对账 Job 遍历用）。 */
    @Query("""
            SELECT DISTINCT o.branch.id FROM ShopOrder o
            WHERE o.status IN :statuses AND o.paidAt IS NOT NULL
            """)
    List<Long> findDistinctBranchIdsWithActivePrepQueue(
            @Param("statuses") Collection<OrderStatus> statuses
    );

    default List<Long> findDistinctBranchIdsWithActivePrepQueue() {
        return findDistinctBranchIdsWithActivePrepQueue(List.of(OrderStatus.PREPARING));
    }

    /** 按 {@code paid_at ASC} 列出网点制作队列订单（对账重建 Redis 用）。 */
    @Query("""
            SELECT o FROM ShopOrder o
            WHERE o.branch.id = :branchId
              AND o.status IN :statuses
              AND o.paidAt IS NOT NULL
            ORDER BY o.paidAt ASC, o.id ASC
            """)
    List<ShopOrder> findPrepQueueOrdersByBranch(
            @Param("branchId") Long branchId,
            @Param("statuses") Collection<OrderStatus> statuses
    );

    default List<ShopOrder> findPrepQueueOrdersByBranch(Long branchId) {
        return findPrepQueueOrdersByBranch(branchId, List.of(OrderStatus.PREPARING));
    }

    @Query(value = """
            SELECT b.id, b.name,
                   COUNT(o.id),
                   COALESCE(SUM(o.total_amount), 0)
            FROM orders o
            INNER JOIN branches b ON b.id = o.branch_id AND b.deleted = 0
            WHERE o.status IN ('PREPARING', 'PICKED_UP', 'PAID')
              AND o.paid_at >= :rangeStart AND o.paid_at < :rangeEnd
            GROUP BY b.id, b.name
            ORDER BY COUNT(o.id) DESC, b.id ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<Object[]> findBranchSalesTopInRange(
            @Param("rangeStart") Instant rangeStart,
            @Param("rangeEnd") Instant rangeEnd,
            @Param("limit") int limit
    );

    @Query(value = """
            SELECT b.id,
                   COUNT(o.id),
                   COALESCE(SUM(o.total_amount), 0)
            FROM orders o
            INNER JOIN branches b ON b.id = o.branch_id AND b.deleted = 0
            WHERE o.status IN ('PREPARING', 'PICKED_UP', 'PAID')
              AND o.paid_at >= :rangeStart AND o.paid_at < :rangeEnd
            GROUP BY b.id
            ORDER BY COUNT(o.id) DESC, b.id ASC
            """, nativeQuery = true)
    List<Object[]> findBranchSalesAggregatesInRange(
            @Param("rangeStart") Instant rangeStart,
            @Param("rangeEnd") Instant rangeEnd
    );

    /**
     * 查询可自动取餐的订单（轻量查询，仅返回 orderId 和 branchId）。
     * 条件：status = PREPARING AND estimatedPickupAt IS NOT NULL AND estimatedPickupAt < cutoffTime
     * 按 estimatedPickupAt ASC 排序，优先处理超时更久的订单。
     *
     * @param cutoffTime 当前时间减去宽限期的时间点
     * @param pageable 分页查询，限制每批处理数量
     * @return 订单 ID 与网点 ID 的轻量 DTO 列表
     */
    @Query("""
            SELECT new com.milktea.web.dto.BranchOrderIdDto(o.id, o.branch.id)
            FROM ShopOrder o
            WHERE o.status = 'PREPARING'
            AND o.estimatedPickupAt IS NOT NULL
            AND o.estimatedPickupAt < :cutoffTime
            ORDER BY o.estimatedPickupAt ASC
            """)
    List<BranchOrderIdDto> findAutoPickupableOrderIds(
            @Param("cutoffTime") Instant cutoffTime,
            Pageable pageable
    );

    @Query("""
            SELECT o FROM ShopOrder o JOIN FETCH o.branch b
            WHERE o.paidAt >= :since
              AND o.status IN :paidLike
              AND b.deleted = false
            ORDER BY o.paidAt ASC
            """)
    List<ShopOrder> findRecentPaidLikeOrders(
            @Param("since") Instant since,
            @Param("paidLike") Collection<OrderStatus> paidLike,
            Pageable pageable
    );

    @Query("""
            SELECT o FROM ShopOrder o JOIN FETCH o.branch b
            WHERE o.paidAt >= :since
              AND o.status = 'USER_CANCELLED_AFTER_PAY'
              AND b.deleted = false
            ORDER BY o.cancelledAt ASC
            """)
    List<ShopOrder> findRecentCancelledAfterPayOrders(
            @Param("since") Instant since,
            Pageable pageable
    );
}
