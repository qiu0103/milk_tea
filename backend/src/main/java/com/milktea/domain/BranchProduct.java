package com.milktea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "branch_products")
public class BranchProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false, foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int inventory;

    @Column(name = "daily_inventory", nullable = false)
    private int dailyInventory;

    @Enumerated(EnumType.STRING)
    @Column(name = "sellable_status", nullable = false, length = 16)
    private BranchSellable sellableStatus = BranchSellable.ONLINE;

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

    /** 获取门店。 */
    public Branch getBranch() {
        return branch;
    }

    /** 设置门店。 */
    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    /** 获取商品。 */
    public Product getProduct() {
        return product;
    }

    /** 设置商品。 */
    public void setProduct(Product product) {
        this.product = product;
    }

    /** 获取库存。 */
    public int getInventory() {
        return inventory;
    }

    /** 设置库存。 */
    public void setInventory(int inventory) {
        this.inventory = inventory;
    }

    /** 获取每日库存。 */
    public int getDailyInventory() {
        return dailyInventory;
    }

    /** 设置每日库存。 */
    public void setDailyInventory(int dailyInventory) {
        this.dailyInventory = dailyInventory;
    }

    /** 获取可售状态。 */
    public BranchSellable getSellableStatus() {
        return sellableStatus;
    }

    /** 设置可售状态。 */
    public void setSellableStatus(BranchSellable sellableStatus) {
        this.sellableStatus = sellableStatus;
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
