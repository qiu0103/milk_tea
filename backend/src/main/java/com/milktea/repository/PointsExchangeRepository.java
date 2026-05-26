package com.milktea.repository;

import com.milktea.domain.PointsExchange;
import com.milktea.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointsExchangeRepository extends JpaRepository<PointsExchange, Long> {

    /** 查找用户订单创建时间desc。 */
    Page<PointsExchange> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);

    /** 处理 existsByExchangeNo 逻辑。 */
    boolean existsByExchangeNo(String exchangeNo);
}
