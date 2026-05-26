package com.milktea.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.List;

/** 商品规格栏（如「甜度」「冰量」），其下有多条可选标签 {@link ProductOptionValue}。 */
@Entity
@Table(name = "product_option_groups")
public class ProductOptionGroup {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @BatchSize(size = 64)
    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    private List<ProductOptionValue> values = new ArrayList<>();

    /** 获取ID。 */
    public Long getId() {
        return id;
    }

    /** 设置ID。 */
    public void setId(Long id) {
        this.id = id;
    }

    /** 获取商品。 */
    public Product getProduct() {
        return product;
    }

    /** 设置商品。 */
    public void setProduct(Product product) {
        this.product = product;
    }

    /** 获取名称。 */
    public String getName() {
        return name;
    }

    /** 设置名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取sort订单。 */
    public int getSortOrder() {
        return sortOrder;
    }

    /** 设置sort订单。 */
    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    /** 获取值。 */
    public List<ProductOptionValue> getValues() {
        return values;
    }

    /** 设置值。 */
    public void setValues(List<ProductOptionValue> values) {
        this.values = values;
    }
}
