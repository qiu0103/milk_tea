package com.milktea.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SmsSendRequest(
        @NotBlank @Pattern(regexp = "^1[3-9]\\d{9}$") String phone
) {
    public SmsSendRequest {
        phone = phone == null ? null : phone.trim();
    }
}
