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

import java.time.Instant;

@Entity
@Table(name = "points_exchange")
public class PointsExchange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 16)
    private ExchangeTargetType targetType;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @Column(name = "points_spent", nullable = false)
    private int pointsSpent;

    @Column(name = "exchange_no", nullable = false, unique = true, length = 32)
    private String exchangeNo;

    @Column(name = "user_coupon_id")
    private Long userCouponId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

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

    /** 获取目标type。 */
    public ExchangeTargetType getTargetType() {
        return targetType;
    }

    /** 设置目标type。 */
    public void setTargetType(ExchangeTargetType targetType) {
        this.targetType = targetType;
    }

    /** 获取目标ID。 */
    public Long getTargetId() {
        return targetId;
    }

    /** 设置目标ID。 */
    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    /** 获取积分spent。 */
    public int getPointsSpent() {
        return pointsSpent;
    }

    /** 设置积分spent。 */
    public void setPointsSpent(int pointsSpent) {
        this.pointsSpent = pointsSpent;
    }

    /** 获取兑换编号。 */
    public String getExchangeNo() {
        return exchangeNo;
    }

    /** 设置兑换编号。 */
    public void setExchangeNo(String exchangeNo) {
        this.exchangeNo = exchangeNo;
    }

    /** 获取用户优惠券ID。 */
    public Long getUserCouponId() {
        return userCouponId;
    }

    /** 设置用户优惠券ID。 */
    public void setUserCouponId(Long userCouponId) {
        this.userCouponId = userCouponId;
    }

    /** 获取创建时间。 */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
