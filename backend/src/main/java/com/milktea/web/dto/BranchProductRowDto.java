package com.milktea.web.dto;

public record BranchProductRowDto(Long id, Long productId, String productName, int inventory, int dailyInventory, String sellableStatus) {
    /** 处理门店商品行的 from 逻辑。 */
    public static BranchProductRowDto from(com.milktea.domain.BranchProduct bp) {
        /** 处理门店商品行的 BranchProductRowDto 逻辑。 */
        return new BranchProductRowDto(
                bp.getId(),
                bp.getProduct().getId(),
                bp.getProduct().getName(),
                bp.getInventory(),
                bp.getDailyInventory(),
                bp.getSellableStatus().name());
    }
}
