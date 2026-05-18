package com.milktea.web.dto;

public record UserExchangeEntryDto(
        String targetType,
        String targetName,
        int pointsSpent,
        String exchangeNo,
        String createdAt
) {
}
