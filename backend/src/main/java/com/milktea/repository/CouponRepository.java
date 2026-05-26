package com.milktea.repository;

import com.milktea.domain.Coupon;
import com.milktea.domain.CouponShelfStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    /** 查找状态validuntilgreaterthanequal订单listed时间desc。 */
    List<Coupon> findByStatusAndValidUntilGreaterThanEqualOrderByListedAtDesc(
            CouponShelfStatus status,
            LocalDate todayInclusive
    );

    /** 查找all订单listed时间desc。 */
    Page<Coupon> findAllByOrderByListedAtDesc(Pageable pageable);
}
