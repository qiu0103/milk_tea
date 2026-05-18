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

    List<ShopOrder> findByUserIdAndStatusAndPaidAtGreaterThanEqualAndPaidAtLessThan(
            Long userId,
            OrderStatus status,
            Instant paidFromInclusive,
            Instant paidToExclusive
    );

    List<ShopOrder> findAllByStatusAndCreatedAtBefore(OrderStatus status, Instant createdBefore);

    Page<ShopOrder> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Optional<ShopOrder> findByIdAndUserId(Long id, Long userId);

    Optional<ShopOrder> findByOrderNo(String orderNo);

    Page<ShopOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);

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
    int markUserCancelledAfterPayIfStillPaid(
            @Param("id") Long id,
            @Param("userId") Long userId,
            @Param("paid") OrderStatus paid,
            @Param("cancelled") OrderStatus cancelled,
            @Param("cancelledAt") Instant cancelledAt,
            @Param("cancelReason") OrderCancelReason cancelReason,
            @Param("updatedAt") Instant updatedAt
    );
}
