package com.milktea.web.dto;

import com.milktea.domain.CouponIssueChannel;
import com.milktea.domain.CouponShelfStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AdminCouponDto(
        long id,
        String title,
        BigDecimal deductAmount,
        int pointsRequired,
        LocalDate validUntil,
        Instant listedAt,
        CouponShelfStatus status,
        CouponIssueChannel issueChannel,
        Instant createdAt,
        Instant updatedAt
) {
}
