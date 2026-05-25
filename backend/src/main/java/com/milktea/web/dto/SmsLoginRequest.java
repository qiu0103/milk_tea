package com.milktea.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record SmsLoginRequest(
        @NotBlank @Pattern(regexp = "^1[3-9]\\d{9}$") String phone,
        @NotBlank @Pattern(regexp = "^\\d{6}$") String code
) {
    public SmsLoginRequest {
        phone = phone == null ? null : phone.trim();
        code = code == null ? null : code.trim();
    }
}
