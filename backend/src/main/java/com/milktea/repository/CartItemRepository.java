package com.milktea.repository;

import com.milktea.domain.CartItem;
import com.milktea.domain.CartItemStatus;
import com.milktea.domain.OrderStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByUserIdAndBranch_IdAndStatusOrderByIdAsc(
            Long userId, Long branchId, CartItemStatus status);

    List<CartItem> findByUserIdAndBranch_IdAndStatusInOrderByIdAsc(
            Long userId, Long branchId, Collection<CartItemStatus> statuses);

    /**
     * 顾客端购物车列表：排除仍挂在已支付/已关闭订单上的脏数据（有 {@code shopOrder} 且订单非待支付时会误显示但无法下单）。
     */
    @Query("""
            SELECT c FROM CartItem c LEFT JOIN c.shopOrder so
            WHERE c.userId = :userId AND c.branch.id = :branchId
              AND c.status IN :statuses
              AND (so IS NULL OR so.status = :pendingPayment)
            ORDER BY c.id ASC
            """)
    List<CartItem> findVisibleForCustomer(
            @Param("userId") Long userId,
            @Param("branchId") Long branchId,
            @Param("statuses") List<CartItemStatus> statuses,
            @Param("pendingPayment") OrderStatus pendingPayment);

    /** 可与新订单关联的行：必须未挂 order_id；显式 JPQL，避免派生方法解析异常。 */
    @Query("""
            SELECT c FROM CartItem c
            WHERE c.userId = :userId AND c.branch.id = :branchId
              AND c.status IN :statuses
              AND c.shopOrder IS NULL
            ORDER BY c.id ASC
            """)
    List<CartItem> findCheckoutable(
            @Param("userId") Long userId,
            @Param("branchId") Long branchId,
            @Param("statuses") List<CartItemStatus> statuses);

    /** 未关联待支付订单的购物车行（可再次结算、可加购合并） */
    List<CartItem> findByUserIdAndBranch_IdAndStatusAndShopOrderIsNullOrderByIdAsc(
            Long userId, Long branchId, CartItemStatus status);

    Optional<CartItem> findByIdAndUserIdAndBranch_Id(Long id, Long userId, Long branchId);

    Optional<CartItem> findByUserIdAndBranch_IdAndProductIdAndSelectedOptionValueIdsJsonAndStatusAndShopOrderIsNull(
            Long userId,
            Long branchId,
            Long productId,
            String selectedOptionValueIdsJson,
            CartItemStatus status
    );

    /** 多件拆行同款同规格时用；按 id 升序抵扣数量。 */
    List<CartItem> findByUserIdAndBranch_IdAndProductIdAndSelectedOptionValueIdsJsonAndStatusAndShopOrderIsNullOrderByIdAsc(
            Long userId,
            Long branchId,
            Long productId,
            String selectedOptionValueIdsJson,
            CartItemStatus status
    );

    /** 已支付订单上仍为待支付态的购物车行，供补偿任务扫描。 */
    @Query("""
            SELECT DISTINCT c.shopOrder.id FROM CartItem c
            WHERE c.status = :pendingPayment
              AND c.shopOrder.status IN :paidLikeStatuses
            ORDER BY c.shopOrder.id ASC
            """)
    List<Long> findOrderIdsWithPendingPaymentCartOnPaidOrders(
            @Param("pendingPayment") CartItemStatus pendingPayment,
            @Param("paidLikeStatuses") Collection<OrderStatus> paidLikeStatuses,
            Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE CartItem c SET c.status = :paid, c.updatedAt = :now WHERE c.shopOrder.id = :orderId AND c.status <> :paid")
    int updateCartItemsToPaidForOrder(
            @Param("orderId") Long orderId, @Param("paid") CartItemStatus paid, @Param("now") Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE CartItem c SET c.status = :inCart, c.shopOrder = NULL, c.updatedAt = :now "
            + "WHERE c.shopOrder.id = :orderId AND c.status <> :paid")
    int unlinkNonPaidCartItemsFromOrder(
            @Param("orderId") Long orderId,
            @Param("inCart") CartItemStatus inCart,
            @Param("paid") CartItemStatus paid,
            @Param("now") Instant now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE CartItem c SET c.status = :inCart, c.shopOrder = NULL, c.updatedAt = :now "
            + "WHERE c.shopOrder.id = :orderId AND c.status = :paid")
    int unlinkPaidCartItemsBackToCart(
            @Param("orderId") Long orderId,
            @Param("inCart") CartItemStatus inCart,
            @Param("paid") CartItemStatus paid,
            @Param("now") Instant now);
}
