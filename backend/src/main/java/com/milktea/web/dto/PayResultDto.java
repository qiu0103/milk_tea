package com.milktea.web.dto;

public record PayResultDto(Long orderId, String orderNo, String status, boolean alreadyPaid) {
}
