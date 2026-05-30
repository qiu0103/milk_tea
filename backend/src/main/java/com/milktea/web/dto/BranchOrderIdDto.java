package com.milktea.web.dto;

/**
 * 用于自动取餐批量查询时轻量返回订单 ID 与网点 ID 的 DTO。
 * 避免加载完整实体以提升查询性能。
 *
 * @param orderId 订单 ID
 * @param branchId 网点 ID
 */
public record BranchOrderIdDto(
        Long orderId,
        Long branchId
) {
}
