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
@Table(name = "user_point_log")
public class UserPointLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false, length = 16)
    private PointChangeType changeType;

    /** 获取为正、抵扣为负（与需求对账一致）。 */
    @Column(nullable = false)
    private int delta;

    @Column(name = "related_no", nullable = false, length = 64)
    private String relatedNo;

    @Column(name = "balance_after")
    private Integer balanceAfter;

    @Column(length = 255)
    private String remark;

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

    /** 获取变更type。 */
    public PointChangeType getChangeType() {
        return changeType;
    }

    /** 设置变更type。 */
    public void setChangeType(PointChangeType changeType) {
        this.changeType = changeType;
    }

    /** 获取delta。 */
    public int getDelta() {
        return delta;
    }

    /** 设置delta。 */
    public void setDelta(int delta) {
        this.delta = delta;
    }

    /** 获取related编号。 */
    public String getRelatedNo() {
        return relatedNo;
    }

    /** 设置related编号。 */
    public void setRelatedNo(String relatedNo) {
        this.relatedNo = relatedNo;
    }

    /** 获取balance之后。 */
    public Integer getBalanceAfter() {
        return balanceAfter;
    }

    /** 设置balance之后。 */
    public void setBalanceAfter(Integer balanceAfter) {
        this.balanceAfter = balanceAfter;
    }

    /** 获取remark。 */
    public String getRemark() {
        return remark;
    }

    /** 设置remark。 */
    public void setRemark(String remark) {
        this.remark = remark;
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
