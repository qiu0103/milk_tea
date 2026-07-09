package com.milktea.web.dto.smartorder.stats;

public record SmartOrderBranchStatItemDto(
        int rank,
        Long branchId,
        String branchName,
        long callCount
) {
    public SmartOrderBranchStatItemDto withRank(int rank) {
        return new SmartOrderBranchStatItemDto(rank, branchId, branchName, callCount);
    }
}
