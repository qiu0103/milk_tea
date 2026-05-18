package com.milktea.web.dto;

import com.milktea.domain.BranchStatus;

public record BranchSummaryDto(Long id, String name, String code, String address, String phone, BranchStatus status) {}
