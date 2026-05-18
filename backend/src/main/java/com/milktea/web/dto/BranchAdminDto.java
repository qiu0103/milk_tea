package com.milktea.web.dto;

import com.milktea.domain.BranchStatus;

public record BranchAdminDto(Long id, String name, String code, String address, String phone, BranchStatus status, int sortOrder) {}
