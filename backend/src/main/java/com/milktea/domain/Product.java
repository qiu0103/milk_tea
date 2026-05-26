package com.milktea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false, length = 2048)
    private String description = "";

    @Column(name = "image_url", nullable = false, length = 1024)
    private String imageUrl = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "shelf_status", nullable = false, length = 32)
    private ProductShelfStatus shelfStatus = ProductShelfStatus.OFF_SHELF;

    @Column(nullable = false)
    private int inventory;

    @Column(name = "daily_inventory", nullable = false)
    private int dailyInventory;

    @Column(name = "is_deleted", nullable = false)
    private boolean deleted;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    /** 管理端配置的规格栏及选项；保存商品时整体替换。 */
    @BatchSize(size = 64)
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<ProductOptionGroup> optionGroups = new ArrayList<>();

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

    /** 获取价格。 */
    public BigDecimal getPrice() {
        return price;
    }

    /** 设置价格。 */
    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    /** 获取描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取图片URL。 */
    public String getImageUrl() {
        return imageUrl;
    }

    /** 设置图片URL。 */
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    /** 获取上下架状态。 */
    public ProductShelfStatus getShelfStatus() {
        return shelfStatus;
    }

    /** 设置上下架状态。 */
    public void setShelfStatus(ProductShelfStatus shelfStatus) {
        this.shelfStatus = shelfStatus;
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

    /** 判断是否删除状态。 */
    public boolean isDeleted() {
        return deleted;
    }

    /** 设置删除状态。 */
    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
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

    /** 获取规格列表。 */
    public List<ProductOptionGroup> getOptionGroups() {
        return optionGroups;
    }

    /** 设置规格列表。 */
    public void setOptionGroups(List<ProductOptionGroup> optionGroups) {
        this.optionGroups = optionGroups;
    }
}
