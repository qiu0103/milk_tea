package com.milktea.repository;

import com.milktea.domain.OrderCancelReason;
import com.milktea.domain.OrderStatus;
import com.milktea.domain.ShopOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {

    /** 查找用户ID状态已支付时间greaterthanequal已支付时间lessthan。 */
    List<ShopOrder> findByUserIdAndStatusAndPaidAtGreaterThanEqualAndPaidAtLessThan(
            Long userId,
            OrderStatus status,
            Instant paidFromInclusive,
            Instant paidToExclusive
    );

    /** 查找all状态创建时间before。 */
    List<ShopOrder> findAllByStatusAndCreatedAtBefore(OrderStatus status, Instant createdBefore);

    /** 查找用户ID订单创建时间desc。 */
    Page<ShopOrder> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    /** 查找ID用户ID。 */
    Optional<ShopOrder> findByIdAndUserId(Long id, Long userId);

    /** 查找订单编号。 */
    Optional<ShopOrder> findByOrderNo(String orderNo);

    /** 查找all订单创建时间desc。 */
    Page<ShopOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /** 查找all门店ID订单创建时间desc。 */
    Page<ShopOrder> findAllByBranch_IdOrderByCreatedAtDesc(Long branchId, Pageable pageable);

    /** 仅当仍为待支付时置为已支付，用于支付幂等与并发下最多成功一次。 */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ShopOrder o
            SET o.status = :paid,
                o.paidAt = :paidAt,
                o.updatedAt = :updatedAt
            WHERE o.id = :id AND o.userId = :userId AND o.status = :pending
            """)
    /** 标记已支付ifstill待处理。 */
    int markPaidIfStillPending(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("pending") OrderStatus pending,
            @Param("paid") OrderStatus paid,
            @Param("paidAt") Instant paidAt,
            @Param("updatedAt") Instant updatedAt
    );

    /** 仅当仍为已支付时置为支付后用户退单终态，用于退单幂等与并发下最多成功一次。 */
    @Modifying(clearAutomatically = true)
    @Query("""
            UPDATE ShopOrder o
            SET o.status = :cancelled,
                o.cancelledAt = :cancelledAt,
                o.cancelReason = :cancelReason,
                o.updatedAt = :updatedAt
            WHERE o.id = :id AND o.userId = :userId AND o.status = :paid
            """)
    /** 标记用户取消之后支付ifstill已支付。 */
    int markUserCancelledAfterPayIfStillPaid(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("paid") OrderStatus paid,
            @Param("cancelled") OrderStatus cancelled,
            @Param("cancelledAt") Instant cancelledAt,
            @Param("cancelReason") OrderCancelReason cancelReason,
            @Param("updatedAt") Instant updatedAt
    );

    @Query(value = """
            SELECT b.id, b.name,
                   COUNT(o.id),
                   COALESCE(SUM(o.total_amount), 0)
            FROM orders o
            INNER JOIN branches b ON b.id = o.branch_id AND b.deleted = 0
            WHERE o.status = 'PAID'
              AND o.paid_at >= :rangeStart AND o.paid_at < :rangeEnd
            GROUP BY b.id, b.name
            /** 处理 COUNT 逻辑。 */
            ORDER BY COUNT(o.id) DESC, b.id ASC
            LIMIT :limit
            """, nativeQuery = true)
    /** 查找门店销量topinrange。 */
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
            WHERE o.status = 'PAID'
              AND o.paid_at >= :rangeStart AND o.paid_at < :rangeEnd
            GROUP BY b.id
            /** 处理 COUNT 逻辑。 */
            ORDER BY COUNT(o.id) DESC, b.id ASC
            """, nativeQuery = true)
    /** 查找门店销量aggregatesinrange。 */
    List<Object[]> findBranchSalesAggregatesInRange(
            @Param("rangeStart") Instant rangeStart,
            @Param("rangeEnd") Instant rangeEnd
    );
}
