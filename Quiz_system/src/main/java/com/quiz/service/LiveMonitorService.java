package com.quiz.service;

import com.quiz.config.NetworkRateLimitFilter;
import com.quiz.dto.MonitorEvent;
import com.quiz.dto.MonitorSnapshotResponse;
import com.quiz.dto.MonitorSnapshotResponse.NetworkMetrics;
import com.quiz.dto.QuizSessionResponse;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Streams real-time OS, Network, and Thread telemetry over HTTP Server-Sent Events (SSE)
 * to connected Admin clients.
 */
@Service
public class LiveMonitorService {

    private final CopyOnWriteArrayList<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    private final SystemMetricsService systemMetricsService;
    private final QuizSessionService quizSessionService;
    private final NetworkStatsService networkStatsService;
    private final AuditLogService auditLogService;
    private final NetworkRateLimitFilter rateLimitFilter;

    public LiveMonitorService(
            SystemMetricsService systemMetricsService,
            QuizSessionService quizSessionService,
            NetworkStatsService networkStatsService,
            AuditLogService auditLogService,
            NetworkRateLimitFilter rateLimitFilter
    ) {
        this.systemMetricsService = systemMetricsService;
        this.quizSessionService = quizSessionService;
        this.networkStatsService = networkStatsService;
        this.auditLogService = auditLogService;
        this.rateLimitFilter = rateLimitFilter;
    }

    public SseEmitter subscribe() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);
        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> {
            emitter.complete();
            emitters.remove(emitter);
        });
        emitter.onError(ex -> emitters.remove(emitter));

        try {
            emitter.send(SseEmitter.event().name("snapshot").data(buildSnapshot()));
        } catch (IOException ex) {
            emitters.remove(emitter);
        }
        return emitter;
    }

    public MonitorSnapshotResponse buildSnapshot() {
        List<QuizSessionResponse> activeSessions = quizSessionService.getActiveSessions();
        return new MonitorSnapshotResponse(
                systemMetricsService.collectSystemMetrics(),
                systemMetricsService.collectThreadMetrics(
                        activeSessions.size(),
                        quizSessionService.getTotalStartedCount(),
                        quizSessionService.getExpiredCount()
                ),
                new NetworkMetrics(
                        emitters.size(),
                        networkStatsService.getTotalApiRequests(),
                        networkStatsService.getRateLimitedRequests(),
                        rateLimitFilter.getMaxRequestsPerMinute()
                ),
                auditLogService.getMetrics(),
                activeSessions,
                networkStatsService.getRecentRequests(),
                auditLogService.getRecentLogs()
        );
    }

    @Async("quizTaskExecutor")
    @EventListener
    public void onMonitorEvent(MonitorEvent event) {
        broadcastSnapshot();
    }

    @Scheduled(fixedRate = 5_000)
    public void scheduledPulse() {
        if (!emitters.isEmpty()) {
            broadcastSnapshot();
        }
    }

    public void broadcastSnapshot() {
        if (emitters.isEmpty()) {
            return;
        }
        MonitorSnapshotResponse snapshot = buildSnapshot();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("snapshot").data(snapshot));
            } catch (Exception ex) {
                emitters.remove(emitter);
            }
        }
    }
}
