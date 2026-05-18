package com.milktea.web.dto;

import com.milktea.domain.CouponShelfStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AdminCouponUpsertRequest(
        @NotBlank String title,
        @NotNull @Positive BigDecimal deductAmount,
        @NotNull @Positive Integer pointsRequired,
        @NotNull LocalDate validUntil,
        @NotNull Instant listedAt,
        @NotNull CouponShelfStatus status
) {
}
