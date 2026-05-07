package com.milktea.web.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartLineDto(
        Long id,
        Long productId,
        Integer quantity,
        List<Long> selectedOptionValueIds,
        String productName,
        BigDecimal unitPrice,
        String imageUrl,
        String optionsLabel,
        String cartStatus,
        /** 非空表示该行已关联待支付订单，支付完成前仍展示在购物车中但不可改数量 */
        Long lockedOrderId
) {
}
