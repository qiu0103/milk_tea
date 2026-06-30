package com.milktea.service;

import com.milktea.web.dto.OrderImportJobStatusDto;
import com.milktea.web.dto.OrderImportResultDto;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class OrderImportJobRegistry {

    /**
     * 注册表中最多保留多少个最近导入任务的状态。
     * 超过该阈值后自动淘汰访问最久的那一个，避免历史 job 无限堆积导致内存泄漏。
     */
    private static final int MAX_JOBS = 1000;

    private static final class JobState {
        volatile String status = "RUNNING";
        volatile int processedOrderGroups;
        volatile int totalOrderGroups;
        volatile OrderImportResultDto result;
        volatile String errorMessage;
    }

    // accessOrder=true：get/put 命中的 entry 移到链尾，链头即"最久未访问"的任务，
    // 由 removeEldestEntry 在达到容量上限时自动淘汰。
    // 用 synchronizedMap 包一层保证并发安全（job 注册写不频繁，开销可忽略）。
    private final Map<String, JobState> jobs =
            Collections.synchronizedMap(
                    new LinkedHashMap<String, JobState>(256, 0.75f, true) {
                        @Override
                        protected boolean removeEldestEntry(Map.Entry<String, JobState> eldest) {
                            return size() > MAX_JOBS;
                        }
                    });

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
