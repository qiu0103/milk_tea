package com.milktea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ConstraintMode;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 128)
    private String passwordHash;

    @Convert(converter = RoleColumnConverter.class)
    @Column(nullable = false, length = 32)
    private Role role;

    /** {@link Role#ADMIN_BRANCH} 必填，绑定唯一网点 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "branch_id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private Branch branch;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    /** 消费积分余额（发放/扣回见 OrderService）。 */
    @Column(nullable = false)
    private int points = 0;

    /** 获取ID。 */
    public Long getId() {
        return id;
    }

    /** 设置ID。 */
    public void setId(Long id) {
        this.id = id;
    }

    /** 获取username。 */
    public String getUsername() {
        return username;
    }

    /** 设置username。 */
    public void setUsername(String username) {
        this.username = username;
    }

    /** 获取密码hash。 */
    public String getPasswordHash() {
        return passwordHash;
    }

    /** 设置密码hash。 */
    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    /** 获取角色。 */
    public Role getRole() {
        return role;
    }

    /** 设置角色。 */
    public void setRole(Role role) {
        this.role = role;
    }

    /** 获取门店。 */
    public Branch getBranch() {
        return branch;
    }

    /** 设置门店。 */
    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    /** 获取创建时间。 */
    public Instant getCreatedAt() {
        return createdAt;
    }

    /** 设置创建时间。 */
    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    /** 获取积分。 */
    public int getPoints() {
        return points;
    }

    /** 设置积分。 */
    public void setPoints(int points) {
        this.points = points;
    }
}
