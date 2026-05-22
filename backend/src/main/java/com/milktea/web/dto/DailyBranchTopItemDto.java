package com.milktea.web.dto;

import java.math.BigDecimal;

public record DailyBranchTopItemDto(
        int rank,
        Long branchId,
        String branchName,
        long orderCount,
        BigDecimal salesAmount
) {}
