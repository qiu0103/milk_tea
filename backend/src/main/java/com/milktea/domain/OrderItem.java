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

import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private ShopOrder order;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name_snapshot", nullable = false, length = 200)
    private String productNameSnapshot;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "line_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal lineTotal;

    /** 下单时选择的规格快照，JSON 数组，元素结构见 {@link com.milktea.web.dto.OptionSnapshotEntry}；无规格商品为 null。 */
    @Column(name = "options_snapshot", columnDefinition = "TEXT")
    private String optionsSnapshot;

    /** 获取ID。 */
    public Long getId() {
        return id;
    }

    /** 设置ID。 */
    public void setId(Long id) {
        this.id = id;
    }

    /** 获取订单。 */
    public ShopOrder getOrder() {
        return order;
    }

    /** 设置订单。 */
    public void setOrder(ShopOrder order) {
        this.order = order;
    }

    /** 获取商品ID。 */
    public Long getProductId() {
        return productId;
    }

    /** 设置商品ID。 */
    public void setProductId(Long productId) {
        this.productId = productId;
    }

    /** 获取商品名称快照。 */
    public String getProductNameSnapshot() {
        return productNameSnapshot;
    }

    /** 设置商品名称快照。 */
    public void setProductNameSnapshot(String productNameSnapshot) {
        this.productNameSnapshot = productNameSnapshot;
    }

    /** 获取unit价格快照。 */
    public BigDecimal getUnitPriceSnapshot() {
        return unitPriceSnapshot;
    }

    /** 设置unit价格快照。 */
    public void setUnitPriceSnapshot(BigDecimal unitPriceSnapshot) {
        this.unitPriceSnapshot = unitPriceSnapshot;
    }

    /** 获取quantity。 */
    public int getQuantity() {
        return quantity;
    }

    /** 设置quantity。 */
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    /** 获取明细总额。 */
    public BigDecimal getLineTotal() {
        return lineTotal;
    }

    /** 设置明细总额。 */
    public void setLineTotal(BigDecimal lineTotal) {
        this.lineTotal = lineTotal;
    }

    /** 获取options快照。 */
    public String getOptionsSnapshot() {
        return optionsSnapshot;
    }

    /** 设置options快照。 */
    public void setOptionsSnapshot(String optionsSnapshot) {
        this.optionsSnapshot = optionsSnapshot;
    }
}
