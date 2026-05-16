package com.milktea.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 64) String username,
        @NotBlank String password
) {
    public LoginRequest {
        username = username == null ? null : username.trim();
        password = password == null ? null : password.trim();
    }
}
