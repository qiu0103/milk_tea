package com.milktea.repository;

import com.milktea.domain.CartItem;
import com.milktea.domain.CartItemStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    List<CartItem> findByUserIdAndStatusOrderByIdAsc(Long userId, CartItemStatus status);

    List<CartItem> findByUserIdAndStatusInOrderByIdAsc(Long userId, Collection<CartItemStatus> statuses);

    /** 未关联待支付订单的购物车行（可再次结算、可加购合并） */
    List<CartItem> findByUserIdAndStatusAndOrderIsNullOrderByIdAsc(Long userId, CartItemStatus status);

    Optional<CartItem> findByIdAndUserId(Long id, Long userId);

    Optional<CartItem> findByUserIdAndProductIdAndSelectedOptionValueIdsJsonAndStatusAndOrderIsNull(
            Long userId,
            Long productId,
            String selectedOptionValueIdsJson,
            CartItemStatus status
    );

    List<CartItem> findByOrderId(Long orderId);
}
