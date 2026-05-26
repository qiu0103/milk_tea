package com.milktea.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderDetailDto(
        Long id,
        String orderNo,
        Long userId,
        String status,
        BigDecimal totalAmount,
        String createdAt,
        String updatedAt,
        String paidAt,
        boolean canCancelAfterPay,
        String refundableUntil,
        String cancelledAt,
        String cancelReason,
        Long branchId,
        String branchName,
        String estimatedPickupAt,
        String pickedUpAt,
        Integer prepSecondsTotal,
        Integer estimatedWaitMinutes,
        List<OrderItemDto> items
) {
}
