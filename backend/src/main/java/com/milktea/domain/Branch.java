package com.milktea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "branches")
public class Branch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(unique = true, length = 64)
    private String code;

    @Column(length = 512)
    private String address;

    @Column(length = 32)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private BranchStatus status = BranchStatus.OPEN;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(nullable = false)
    private boolean deleted;

    /** 获取ID。 */
    public Long getId() {
        return id;
    }

    /** 设置ID。 */
    public void setId(Long id) {
        this.id = id;
    }

    /** 获取名称。 */
    public String getName() {
        return name;
    }

    /** 设置名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取code。 */
    public String getCode() {
        return code;
    }

    /** 设置code。 */
    public void setCode(String code) {
        this.code = code;
    }

    /** 获取address。 */
    public String getAddress() {
        return address;
    }

    /** 设置address。 */
    public void setAddress(String address) {
        this.address = address;
    }

    /** 获取phone。 */
    public String getPhone() {
        return phone;
    }

    /** 设置phone。 */
    public void setPhone(String phone) {
        this.phone = phone;
    }

    /** 获取状态。 */
    public BranchStatus getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(BranchStatus status) {
        this.status = status;
    }

    /** 获取sort订单。 */
    public int getSortOrder() {
        return sortOrder;
    }

    /** 设置sort订单。 */
    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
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

    /** 判断是否删除状态。 */
    public boolean isDeleted() {
        return deleted;
    }

    /** 设置删除状态。 */
    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }
}
