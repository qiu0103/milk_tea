package com.milktea.web.dto;

public record BranchProductRowDto(Long id, Long productId, String productName, int inventory, int dailyInventory, String sellableStatus) {
    public static BranchProductRowDto from(com.milktea.domain.BranchProduct bp) {
        return new BranchProductRowDto(
                bp.getId(),
                bp.getProduct().getId(),
                bp.getProduct().getName(),
                bp.getInventory(),
                bp.getDailyInventory(),
                bp.getSellableStatus().name());
    }
}
