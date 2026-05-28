package com.milktea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

    @Column(name = "prep_seconds", nullable = false)
    private int prepSeconds = 180;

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

    /** 智能点单用结构化标签（果茶、冰饮、经济等），多对多关联。 */
    @ManyToMany
    @JoinTable(
            name = "product_tags",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "tag_id"))
    private Set<ProductTagDefinition> tags = new HashSet<>();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public ProductShelfStatus getShelfStatus() {
        return shelfStatus;
    }

    public void setShelfStatus(ProductShelfStatus shelfStatus) {
        this.shelfStatus = shelfStatus;
    }

    public int getInventory() {
        return inventory;
    }

    public void setInventory(int inventory) {
        this.inventory = inventory;
    }

    public int getDailyInventory() {
        return dailyInventory;
    }

    public void setDailyInventory(int dailyInventory) {
        this.dailyInventory = dailyInventory;
    }

    public int getPrepSeconds() {
        return prepSeconds;
    }

    public void setPrepSeconds(int prepSeconds) {
        this.prepSeconds = prepSeconds;
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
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

    public List<ProductOptionGroup> getOptionGroups() {
        return optionGroups;
    }

    public void setOptionGroups(List<ProductOptionGroup> optionGroups) {
        this.optionGroups = optionGroups;
    }

    public Set<ProductTagDefinition> getTags() {
        return tags;
    }

    public void setTags(Set<ProductTagDefinition> tags) {
        this.tags = tags;
    }
}
