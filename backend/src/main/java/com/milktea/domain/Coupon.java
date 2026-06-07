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

    /** 发放渠道：积分商城 / 新人赠送 / 回流赠送 */
    @Enumerated(EnumType.STRING)
    @Column(name = "issue_channel", nullable = false, length = 32)
    private CouponIssueChannel issueChannel = CouponIssueChannel.POINTS_MALL;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public BigDecimal getDeductAmount() {
        return deductAmount;
    }

    public void setDeductAmount(BigDecimal deductAmount) {
        this.deductAmount = deductAmount;
    }

    public int getPointsRequired() {
        return pointsRequired;
    }

    public void setPointsRequired(int pointsRequired) {
        this.pointsRequired = pointsRequired;
    }

    public LocalDate getValidUntil() {
        return validUntil;
    }

    public void setValidUntil(LocalDate validUntil) {
        this.validUntil = validUntil;
    }

    public Instant getListedAt() {
        return listedAt;
    }

    public void setListedAt(Instant listedAt) {
        this.listedAt = listedAt;
    }

    public CouponShelfStatus getStatus() {
        return status;
    }

    public void setStatus(CouponShelfStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }

    public CouponIssueChannel getIssueChannel() {
        return issueChannel;
    }

    public void setIssueChannel(CouponIssueChannel issueChannel) {
        this.issueChannel = issueChannel;
    }
}
