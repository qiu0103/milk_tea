package com.milktea.repository;

import com.milktea.domain.Coupon;
import com.milktea.domain.CouponIssueChannel;
import com.milktea.domain.CouponShelfStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    List<Coupon> findByIssueChannelAndStatusAndValidUntilGreaterThanEqualOrderByListedAtDesc(
            CouponIssueChannel issueChannel,
            CouponShelfStatus status,
            LocalDate todayInclusive
    );

    Page<Coupon> findAllByOrderByListedAtDesc(Pageable pageable);

    boolean existsByTitle(String title);

    Optional<Coupon> findByTitle(String title);

    /** 同渠道上架券（R-12 互斥下架用） */
    List<Coupon> findByIssueChannelAndStatus(CouponIssueChannel issueChannel, CouponShelfStatus status);

    Optional<Coupon> findFirstByIssueChannelAndStatusAndValidUntilGreaterThanEqualOrderByListedAtDesc(
            CouponIssueChannel issueChannel,
            CouponShelfStatus status,
            LocalDate today
    );
}
