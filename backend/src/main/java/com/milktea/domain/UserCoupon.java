package com.milktea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "user_coupon")
public class UserCoupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "coupon_id", nullable = false)
    private Coupon coupon;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private UserCouponStatus status = UserCouponStatus.UNUSED;

    @Column(name = "deduct_amount_snapshot", nullable = false, precision = 10, scale = 2)
    private BigDecimal deductAmountSnapshot;

    @Column(name = "valid_until_snapshot", nullable = false)
    private LocalDate validUntilSnapshot;

    @Column(name = "obtained_at", nullable = false)
    private Instant obtainedAt = Instant.now();

    @Column(name = "used_order_id")
    private Long usedOrderId;

    /** 获取ID。 */
    public Long getId() {
        return id;
    }

    /** 获取用户。 */
    public User getUser() {
        return user;
    }

    /** 设置用户。 */
    public void setUser(User user) {
        this.user = user;
    }

    /** 获取优惠券。 */
    public Coupon getCoupon() {
        return coupon;
    }

    /** 设置优惠券。 */
    public void setCoupon(Coupon coupon) {
        this.coupon = coupon;
    }

    /** 获取状态。 */
    public UserCouponStatus getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(UserCouponStatus status) {
        this.status = status;
    }

    /** 获取deductamount快照。 */
    public BigDecimal getDeductAmountSnapshot() {
        return deductAmountSnapshot;
    }

    /** 设置deductamount快照。 */
    public void setDeductAmountSnapshot(BigDecimal deductAmountSnapshot) {
        this.deductAmountSnapshot = deductAmountSnapshot;
    }

    /** 获取validuntil快照。 */
    public LocalDate getValidUntilSnapshot() {
        return validUntilSnapshot;
    }

    /** 设置validuntil快照。 */
    public void setValidUntilSnapshot(LocalDate validUntilSnapshot) {
        this.validUntilSnapshot = validUntilSnapshot;
    }

    /** 获取obtained时间。 */
    public Instant getObtainedAt() {
        return obtainedAt;
    }

    /** 设置obtained时间。 */
    public void setObtainedAt(Instant obtainedAt) {
        this.obtainedAt = obtainedAt;
    }

    /** 获取used订单ID。 */
    public Long getUsedOrderId() {
        return usedOrderId;
    }

    /** 设置used订单ID。 */
    public void setUsedOrderId(Long usedOrderId) {
        this.usedOrderId = usedOrderId;
    }
}
