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
import java.time.LocalDate;

/**
 * 赠券弹窗频控（MySQL 降级）与关闭/领取审计。
 * 同一用户同一自然日至多一条记录（uk_promo_popup_user_date）。
 */
@Entity
@Table(name = "user_promo_popup_log")
public class UserPromoPopupLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** 业务时区 Asia/Shanghai 的自然日 */
    @Column(name = "popup_date", nullable = false)
    private LocalDate popupDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 32)
    private PromoCampaign campaign;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private PromoPopupAction action;

    /** 回流弹窗展示时记录，领取时还原 return_event_key（Redis prev-login 已被消费） */
    @Column(name = "return_event_key", length = 64)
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

    public LocalDate getPopupDate() {
        return popupDate;
    }

    public void setPopupDate(LocalDate popupDate) {
        this.popupDate = popupDate;
    }

    public PromoCampaign getCampaign() {
        return campaign;
    }

    public void setCampaign(PromoCampaign campaign) {
        this.campaign = campaign;
    }

    public PromoPopupAction getAction() {
        return action;
    }

    public void setAction(PromoPopupAction action) {
        this.action = action;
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
