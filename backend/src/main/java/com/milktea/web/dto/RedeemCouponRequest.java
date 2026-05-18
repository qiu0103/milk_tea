package com.milktea.web.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record RedeemCouponRequest(
        @NotNull @Positive Long couponId
) {
}
