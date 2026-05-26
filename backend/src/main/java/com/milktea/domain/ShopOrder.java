package com.milktea.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class ShopOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", nullable = false, unique = true, length = 48)
    private String orderNo;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false, foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private Branch branch;

    @Convert(converter = OrderStatusConverter.class)
    @Column(nullable = false, length = 32, columnDefinition = "VARCHAR(32)")
    private OrderStatus status = OrderStatus.PENDING_PAYMENT;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancel_reason", length = 48, columnDefinition = "VARCHAR(48)")
    private OrderCancelReason cancelReason;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("id ASC")
    private List<OrderItem> items = new ArrayList<>();

    /** 获取ID。 */
    public Long getId() {
        return id;
    }

    /** 设置ID。 */
    public void setId(Long id) {
        this.id = id;
    }

    /** 获取订单编号。 */
    public String getOrderNo() {
        return orderNo;
    }

    /** 设置订单编号。 */
    public void setOrderNo(String orderNo) {
        this.orderNo = orderNo;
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

    /** 获取状态。 */
    public OrderStatus getStatus() {
        return status;
    }

    /** 设置状态。 */
    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    /** 获取总额amount。 */
    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    /** 设置总额amount。 */
    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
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

    /** 获取已支付时间。 */
    public Instant getPaidAt() {
        return paidAt;
    }

    /** 设置已支付时间。 */
    public void setPaidAt(Instant paidAt) {
        this.paidAt = paidAt;
    }

    /** 获取取消时间。 */
    public Instant getCancelledAt() {
        return cancelledAt;
    }

    /** 设置取消时间。 */
    public void setCancelledAt(Instant cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    /** 获取取消reason。 */
    public OrderCancelReason getCancelReason() {
        return cancelReason;
    }

    /** 设置取消reason。 */
    public void setCancelReason(OrderCancelReason cancelReason) {
        this.cancelReason = cancelReason;
    }

    /** 获取items。 */
    public List<OrderItem> getItems() {
        return items;
    }

    /** 设置items。 */
    public void setItems(List<OrderItem> items) {
        this.items = items;
    }

    /** 添加条目。 */
    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }
}
