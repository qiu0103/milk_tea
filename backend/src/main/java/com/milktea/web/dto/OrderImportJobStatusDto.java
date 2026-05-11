package com.milktea.web.dto;

/**
 * @param status RUNNING | COMPLETED | FAILED
 */
public record OrderImportJobStatusDto(
        String jobId,
        String status,
        int processedOrderGroups,
        int totalOrderGroups,
        OrderImportResultDto result,
        String errorMessage
) {
}
