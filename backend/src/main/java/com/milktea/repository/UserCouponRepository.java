package com.milktea.repository;

import com.milktea.domain.UserCoupon;
import com.milktea.domain.UserCouponStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface UserCouponRepository extends JpaRepository<UserCoupon, Long> {

    Page<UserCoupon> findByUser_IdOrderByObtainedAtDesc(long userId, Pageable pageable);

    @Query("""
            SELECT uc FROM UserCoupon uc
            JOIN FETCH uc.coupon
            WHERE uc.user.id = :userId AND uc.status = :status
            ORDER BY uc.deductAmountSnapshot DESC
            """)
    List<UserCoupon> findByUser_IdAndStatusWithCoupon(
            @Param("userId") long userId,
            @Param("status") UserCouponStatus status
    );

    /**
     * 待支付订单可用券：有效期与减免金额在 SQL 层过滤，排序与 pickBest 一致。
     */
    @Query("""
            SELECT uc FROM UserCoupon uc
            JOIN FETCH uc.coupon
            WHERE uc.user.id = :userId AND uc.status = :status
              AND uc.validUntilSnapshot >= :today
              AND uc.deductAmountSnapshot > :zero
            ORDER BY uc.deductAmountSnapshot DESC, uc.obtainedAt ASC, uc.id ASC
            """)
    List<UserCoupon> findEligibleUnusedWithCoupon(
            @Param("userId") long userId,
            @Param("status") UserCouponStatus status,
            @Param("today") LocalDate today,
            @Param("zero") BigDecimal zero
    );

    @Query("""
            SELECT uc FROM UserCoupon uc
            JOIN FETCH uc.coupon
            WHERE uc.id = :id AND uc.user.id = :userId
            """)
    Optional<UserCoupon> findByIdAndUser_IdWithCoupon(@Param("id") long id, @Param("userId") long userId);

    /** 支付核销：仅当仍为 UNUSED 时置为 USED 并关联订单（并发安全）。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE UserCoupon uc
            SET uc.status = 'USED',
                uc.usedOrderId = :orderId
            WHERE uc.id = :id AND uc.user.id = :userId AND uc.status = 'UNUSED'
            """)
    int markUsedIfUnused(
            @Param("id") long id,
            @Param("userId") long userId,
            @Param("orderId") long orderId
    );

    /** 支付后退单：恢复为 UNUSED 并清空 used_order_id。 */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE UserCoupon uc
            SET uc.status = 'UNUSED',
                uc.usedOrderId = NULL
            WHERE uc.id = :id AND uc.usedOrderId = :orderId
              AND uc.status = 'USED'
            """)
    int restoreIfUsedOnOrder(@Param("id") long id, @Param("orderId") long orderId);
}
