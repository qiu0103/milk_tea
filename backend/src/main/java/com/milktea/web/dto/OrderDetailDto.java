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
        List<OrderItemDto> items,
        /** 商品原价（明细合计） */
        BigDecimal subtotalAmount,
        /** 优惠券抵扣额；待支付为当前选中券计算值，已支付为支付快照 */
        BigDecimal couponDiscount,
        /** 顾客实付金额 */
        BigDecimal payableAmount,
        /** 当前选中用户券 id；无券为 null */
        Long selectedUserCouponId,
        /** 当前选中券标题，展示用 */
        String selectedCouponTitle,
        /** 待支付时可用券列表；非待支付或管理端只读时为 null 或空 */
        List<OrderCouponOptionDto> availableCoupons
) {
}
