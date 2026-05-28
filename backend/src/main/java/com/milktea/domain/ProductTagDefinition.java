package com.milktea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * 商品标签字典项（如「果茶」「冰饮」）。
 * 与规格选项（甜度/冰量）不同，仅用于智能推荐与规则匹配。
 */
@Entity
@Table(name = "product_tag_definitions")
public class ProductTagDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 全局唯一英文键，如 fruit_tea，供 LLM 与过滤规则使用。 */
    @Column(nullable = false, length = 64, unique = true)
    private String code;

    /** 中文展示名，如「果茶」。 */
    @Column(nullable = false, length = 64)
    private String name;

    /** 标签分类：category / temperature / price_tier / flavor / feature */
    @Column(nullable = false, length = 32)
    private String category;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
