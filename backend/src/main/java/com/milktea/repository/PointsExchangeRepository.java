package com.milktea.repository;

import com.milktea.domain.PointsExchange;
import com.milktea.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointsExchangeRepository extends JpaRepository<PointsExchange, Long> {

    Page<PointsExchange> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    boolean existsByExchangeNo(String exchangeNo);
}
