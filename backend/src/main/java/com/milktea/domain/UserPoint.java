package com.milktea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "user_point")
public class UserPoint {

    @Id
    private Long userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "total_points", nullable = false)
    private int totalPoints = 0;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    /** 获取用户ID。 */
    public Long getUserId() {
        return userId;
    }

    /** 设置用户ID。 */
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    /** 获取用户。 */
    public User getUser() {
        return user;
    }

    /** 设置用户。 */
    public void setUser(User user) {
        this.user = user;
    }

    /** 获取总额积分。 */
    public int getTotalPoints() {
        return totalPoints;
    }

    /** 设置总额积分。 */
    public void setTotalPoints(int totalPoints) {
        this.totalPoints = totalPoints;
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
