package com.milktea.service;

import com.milktea.web.dto.OrderImportJobStatusDto;
import com.milktea.web.dto.OrderImportResultDto;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OrderImportJobRegistry {

    private static final class JobState {
        volatile String status = "RUNNING";
        volatile int processedOrderGroups;
        volatile int totalOrderGroups;
        volatile OrderImportResultDto result;
        volatile String errorMessage;
    }

    private final Map<String, JobState> jobs = new ConcurrentHashMap<>();

    public String createJob() {
        String id = UUID.randomUUID().toString();
        jobs.put(id, new JobState());
        return id;
    }

    public void setTotals(String jobId, int totalOrderGroups) {
        JobState j = jobs.get(jobId);
        if (j != null) {
            j.totalOrderGroups = totalOrderGroups;
        }
    }

    public void setProgress(String jobId, int processedOrderGroups, int totalOrderGroups) {
        JobState j = jobs.get(jobId);
        if (j != null) {
            j.processedOrderGroups = processedOrderGroups;
            if (totalOrderGroups > 0) {
                j.totalOrderGroups = totalOrderGroups;
            }
        }
    }

    public void complete(String jobId, OrderImportResultDto result) {
        JobState j = jobs.get(jobId);
        if (j != null) {
            j.status = "COMPLETED";
            j.result = result;
            int done = result.successCount() + result.failCount();
            j.processedOrderGroups = done;
            if (j.totalOrderGroups <= 0) {
                j.totalOrderGroups = done;
            }
        }
    }

    public void fail(String jobId, Throwable t) {
        JobState j = jobs.get(jobId);
        if (j != null) {
            j.status = "FAILED";
            String msg = t.getMessage();
            j.errorMessage = msg != null ? msg : t.getClass().getSimpleName();
        }
    }

    public Optional<OrderImportJobStatusDto> get(String jobId) {
        JobState j = jobs.get(jobId);
        if (j == null) {
            return Optional.empty();
        }
        return Optional.of(new OrderImportJobStatusDto(
                jobId,
                j.status,
                j.processedOrderGroups,
                j.totalOrderGroups,
                j.result,
                j.errorMessage
        ));
    }
}
