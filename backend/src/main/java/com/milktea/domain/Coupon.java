package com.milktea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "coupon")
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 128)
    private String title;

    @Column(name = "deduct_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal deductAmount;

    @Column(name = "points_required", nullable = false)
    private int pointsRequired;

    @Column(name = "valid_until", nullable = false)
    private LocalDate validUntil;

    @Column(name = "listed_at", nullable = false)
    private Instant listedAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private CouponShelfStatus status = CouponShelfStatus.OFF_SHELF;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    /** 获取ID。 */
    public Long getId() {
        return id;
    }

    /** 设置ID。 */
    public void setId(Long id) {
        this.id = id;
    }

    /** 获取title。 */
    public String getTitle() {
        return title;
    }

    /** 设置title。 */
    public void setTitle(String title) {
        this.title = title;
    }

    /** 获取deductamount。 */
    public BigDecimal getDeductAmount() {
        return deductAmount;
    }

    /** 设置deductamount。 */
    public void setDeductAmount(BigDecimal deductAmount) {
        this.deductAmount = deductAmount;
    }

    /** 获取积分required。 */
    public int getPointsRequired() {
        return pointsRequired;
    }

    /** 设置积分required。 */
    public void setPointsRequired(int pointsRequired) {
        this.pointsRequired = pointsRequired;
    }

    /** 获取validuntil。 */
    public LocalDate getValidUntil() {
        return validUntil;
    }

    /** 设置validuntil。 */
    public void setValidUntil(LocalDate validUntil) {
        this.validUntil = validUntil;
    }

    /** 获取listed时间。 */
    public Instant getListedAt() {
        return listedAt;
    }

    /** 设置listed时间。 */
    public void setListedAt(Instant listedAt) {
        this.listedAt = listedAt;
    }

    /** 获取状态。 */
    public CouponShelfStatus getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(CouponShelfStatus status) {
        this.status = status;
    }

    /** 获取创建时间。 */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /** 获取更新时间。 */
    public Instant getUpdatedAt() {
        return updatedAt;
    }

    /** 设置更新时间。 */
    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
