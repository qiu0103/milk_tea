package com.milktea.web.dto;

public record PointLogEntryDto(
        String changeType,
        int delta,
        String relatedNo,
        String remark,
        Integer balanceAfter,
        String createdAt
) {
}
