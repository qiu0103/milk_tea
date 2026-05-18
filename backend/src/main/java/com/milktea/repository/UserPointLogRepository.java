package com.milktea.repository;

import com.milktea.domain.UserPointLog;
import com.milktea.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPointLogRepository extends JpaRepository<UserPointLog, Long> {

    Page<UserPointLog> findByUserOrderByCreatedAtDesc(User user, Pageable pageable);
}
