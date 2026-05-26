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

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "cart_items")
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false, foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private Branch branch;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(nullable = false)
    private int quantity;

    /** 选项 ID 升序 JSON 数组，例如 [1,2]；无规格为 [] */
    @Column(name = "selected_option_value_ids_json", nullable = false, length = 512)
    private String selectedOptionValueIdsJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private CartItemStatus status = CartItemStatus.IN_CART;

    /** 与该购物车行对应的订单；不使用属性名 {@code order}，避免 JPQL/HQL 保留字导致查询异常。 */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id")
    private ShopOrder shopOrder;

    @Column(name = "product_name_snapshot", nullable = false, length = 200)
    private String productNameSnapshot;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(name = "image_url_snapshot", nullable = false, length = 1024)
    private String imageUrlSnapshot;

    @Column(name = "options_label_snapshot", nullable = false, length = 512)
    private String optionsLabelSnapshot = "";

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

    /** 获取用户ID。 */
    public Long getUserId() {
        return userId;
    }

    /** 设置用户ID。 */
    public void setUserId(Long userId) {
        this.userId = userId;
    }

    /** 获取门店。 */
    public Branch getBranch() {
        return branch;
    }

    /** 设置门店。 */
    public void setBranch(Branch branch) {
        this.branch = branch;
    }

    /** 获取商品ID。 */
    public Long getProductId() {
        return productId;
    }

    /** 设置商品ID。 */
    public void setProductId(Long productId) {
        this.productId = productId;
    }

    /** 获取quantity。 */
    public int getQuantity() {
        return quantity;
    }

    /** 设置quantity。 */
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    /** 获取selected规格值idsJSON。 */
    public String getSelectedOptionValueIdsJson() {
        return selectedOptionValueIdsJson;
    }

    /** 设置selected规格值idsJSON。 */
    public void setSelectedOptionValueIdsJson(String selectedOptionValueIdsJson) {
        this.selectedOptionValueIdsJson = selectedOptionValueIdsJson;
    }

    /** 获取状态。 */
    public CartItemStatus getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(CartItemStatus status) {
        this.status = status;
    }

    /** 获取店铺订单。 */
    public ShopOrder getShopOrder() {
        return shopOrder;
    }

    /** 设置店铺订单。 */
    public void setShopOrder(ShopOrder shopOrder) {
        this.shopOrder = shopOrder;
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

    /** 获取图片URL快照。 */
    public String getImageUrlSnapshot() {
        return imageUrlSnapshot;
    }

    /** 设置图片URL快照。 */
    public void setImageUrlSnapshot(String imageUrlSnapshot) {
        this.imageUrlSnapshot = imageUrlSnapshot;
    }

    /** 获取optionslabel快照。 */
    public String getOptionsLabelSnapshot() {
        return optionsLabelSnapshot;
    }

    /** 设置optionslabel快照。 */
    public void setOptionsLabelSnapshot(String optionsLabelSnapshot) {
        this.optionsLabelSnapshot = optionsLabelSnapshot;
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
