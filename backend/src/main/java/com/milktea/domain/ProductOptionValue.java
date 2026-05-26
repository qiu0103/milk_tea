package com.milktea.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** 规格栏下的单个选项标签（展示名）；下单传选项值 ID，服务端校验并写入订单快照文案。 */
@Entity
@Table(name = "product_option_values")
public class ProductOptionValue {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private ProductOptionGroup group;

    @Column(nullable = false, length = 100)
    private String label;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    /** 获取ID。 */
    public Long getId() {
        return id;
    }

    /** 设置ID。 */
    public void setId(Long id) {
        this.id = id;
    }

    /** 获取规格栏。 */
    public ProductOptionGroup getGroup() {
        return group;
    }

    /** 设置规格栏。 */
    public void setGroup(ProductOptionGroup group) {
        this.group = group;
    }

    /** 获取label。 */
    public String getLabel() {
        return label;
    }

    /** 设置label。 */
    public void setLabel(String label) {
        this.label = label;
    }

    /** 获取sort订单。 */
    public int getSortOrder() {
        return sortOrder;
    }

    /** 设置sort订单。 */
    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
