package com.milktea.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BranchAccountResetPasswordRequest(@NotBlank @Size(min = 6, max = 64) String password) {}
