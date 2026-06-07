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

    /** 获取来源：积分兑换或弹窗赠送 */
    @Enumerated(EnumType.STRING)
    @Column(name = "obtain_source", nullable = false, length = 32)
    private UserCouponObtainSource obtainSource = UserCouponObtainSource.REDEEM;

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public Coupon getCoupon() {
        return coupon;
    }

    public void setCoupon(Coupon coupon) {
        this.coupon = coupon;
    }

    public UserCouponStatus getStatus() {
        return status;
    }

    public void setStatus(UserCouponStatus status) {
        this.status = status;
    }

    public BigDecimal getDeductAmountSnapshot() {
        return deductAmountSnapshot;
    }

    public void setDeductAmountSnapshot(BigDecimal deductAmountSnapshot) {
        this.deductAmountSnapshot = deductAmountSnapshot;
    }

    public LocalDate getValidUntilSnapshot() {
        return validUntilSnapshot;
    }

    public void setValidUntilSnapshot(LocalDate validUntilSnapshot) {
        this.validUntilSnapshot = validUntilSnapshot;
    }

    public Instant getObtainedAt() {
        return obtainedAt;
    }

    public void setObtainedAt(Instant obtainedAt) {
        this.obtainedAt = obtainedAt;
    }

    public Long getUsedOrderId() {
        return usedOrderId;
    }

    public void setUsedOrderId(Long usedOrderId) {
        this.usedOrderId = usedOrderId;
    }

    public UserCouponObtainSource getObtainSource() {
        return obtainSource;
    }

    public void setObtainSource(UserCouponObtainSource obtainSource) {
        this.obtainSource = obtainSource;
    }
}
