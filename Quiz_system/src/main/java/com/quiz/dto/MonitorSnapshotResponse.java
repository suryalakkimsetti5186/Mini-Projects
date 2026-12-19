package com.quiz.dto;

import java.util.List;
import java.util.Map;

public record MonitorSnapshotResponse(
        SystemMetrics osMetrics,
        ThreadMetrics threadMetrics,
        NetworkMetrics networkMetrics,
        AuditMetrics auditMetrics,
        List<QuizSessionResponse> activeSessions,
        List<NetworkRequestEntry> recentRequests,
        List<String> recentAuditLogs
) {
    public record SystemMetrics(
            String osName,
            String osArch,
            String osVersion,
            int availableProcessors,
            double processCpuPercent,
            double systemCpuPercent,
            long heapUsedMb,
            long heapMaxMb,
            long physicalMemoryFreeMb,
            long physicalMemoryTotalMb,
            long diskUsableGb,
            long diskTotalGb,
            long uptimeSeconds
    ) {
    }

    public record ThreadMetrics(
            int liveThreads,
            int peakThreads,
            int daemonThreads,
            int activeQuizSessions,
            int totalStartedSessions,
            int expiredSessions,
            Map<String, Integer> threadStates
    ) {
    }

    public record NetworkMetrics(
            int sseConnectedAdmins,
            long totalApiRequests,
            long rateLimitedRequests,
            int maxRequestsPerMinute
    ) {
    }

    public record AuditMetrics(
            int queuedEvents,
            long processedEvents,
            String logFilePath
    ) {
    }

    public record NetworkRequestEntry(
            String timestamp,
            String clientIp,
            String method,
            String path,
            int status,
            long durationMs
    ) {
    }
}
