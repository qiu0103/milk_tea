package com.milktea.repository;

import com.milktea.domain.OrderStatus;
import com.milktea.domain.ShopOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {

    List<ShopOrder> findByUserIdAndStatusAndPaidAtGreaterThanEqualAndPaidAtLessThan(
            Long userId,
            OrderStatus status,
            Instant paidFromInclusive,
            Instant paidToExclusive
    );

    List<ShopOrder> findAllByStatusAndCreatedAtBefore(OrderStatus status, Instant createdBefore);

    Page<ShopOrder> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Optional<ShopOrder> findByIdAndUserId(Long id, Long userId);

    Optional<ShopOrder> findByOrderNo(String orderNo);

    Page<ShopOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
