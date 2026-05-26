package com.milktea.repository;

import com.milktea.domain.UserCoupon;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserCouponRepository extends JpaRepository<UserCoupon, Long> {

    /** 查找用户ID订单obtained时间desc。 */
    Page<UserCoupon> findByUser_IdOrderByObtainedAtDesc(long userId, Pageable pageable);
}
