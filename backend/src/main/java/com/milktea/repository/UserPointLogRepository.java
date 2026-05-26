package com.milktea.repository;

import com.milktea.domain.UserPointLog;
import com.milktea.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPointLogRepository extends JpaRepository<UserPointLog, Long> {

    /** 查找用户订单创建时间desc。 */
    Page<UserPointLog> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
}
