package com.milktea.service.rank;

import com.milktea.domain.ShopOrder;
import org.hibernate.Hibernate;

import java.math.BigDecimal;
import java.time.Instant;

public record BranchSalesRankOrderSnapshot(
        long orderId,
        Instant paidAt,
        long branchId,
        BigDecimal totalAmount,
        boolean branchDeleted
) {
    public static BranchSalesRankOrderSnapshot from(ShopOrder order) {
        Hibernate.initialize(order.getBranch());
        return new BranchSalesRankOrderSnapshot(
                order.getId(),
                order.getPaidAt(),
                order.getBranch().getId(),
                order.getTotalAmount(),
                order.getBranch().isDeleted()
        );
    }
}
