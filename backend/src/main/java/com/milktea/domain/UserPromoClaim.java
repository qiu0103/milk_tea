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

/**
 * 赠送券领取审计：新人终身一次；回流按 return_event_key 每事件一次。
 */
@Entity
@Table(name = "user_promo_claim")
public class UserPromoClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PromoCampaign campaign;

    @Column(name = "coupon_id", nullable = false)
    private Long couponId;

    @Column(name = "user_coupon_id", nullable = false)
    private Long userCouponId;

    /**
     * 幂等键：新人 {@code NEW_USER:{userId}}；回流 {@code {userId}:{上次登录日期}}。
     */
    @Column(name = "return_event_key", nullable = false, length = 64)
    private String returnEventKey;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public PromoCampaign getCampaign() {
        return campaign;
    }

    public void setCampaign(PromoCampaign campaign) {
        this.campaign = campaign;
    }

    public Long getCouponId() {
        return couponId;
    }

    public void setCouponId(Long couponId) {
        this.couponId = couponId;
    }

    public Long getUserCouponId() {
        return userCouponId;
    }

    public void setUserCouponId(Long userCouponId) {
        this.userCouponId = userCouponId;
    }

    public String getReturnEventKey() {
        return returnEventKey;
    }

    public void setReturnEventKey(String returnEventKey) {
        this.returnEventKey = returnEventKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
