package com.milktea.web.dto;

import com.milktea.domain.CouponShelfStatus;
import jakarta.validation.constraints.NotNull;

public record AdminCouponStatusPatchRequest(@NotNull CouponShelfStatus status) {
}
