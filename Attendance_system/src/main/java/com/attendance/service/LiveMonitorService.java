package com.attendance.service;

import com.attendance.config.NetworkRateLimitFilter;
import com.attendance.dto.MonitorEvent;
import com.attendance.dto.MonitorSnapshotResponse;
import com.attendance.dto.MonitorSnapshotResponse.NetworkMetrics;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Streams real-time OS, Network, Thread, and Attendance change events over SSE.
 */
@Service
public class LiveMonitorService {

    private final CopyOnWriteArrayList<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    private final SystemMetricsService systemMetricsService;
    private final NetworkStatsService networkStatsService;
    private final AuditLogService auditLogService;
    private final NetworkRateLimitFilter rateLimitFilter;

    public LiveMonitorService(
            SystemMetricsService systemMetricsService,
            NetworkStatsService networkStatsService,
            AuditLogService auditLogService,
            NetworkRateLimitFilter rateLimitFilter
    ) {
        this.systemMetricsService = systemMetricsService;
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
        return new MonitorSnapshotResponse(
                systemMetricsService.collectSystemMetrics(),
                systemMetricsService.collectThreadMetrics(),
                new NetworkMetrics(
                        emitters.size(),
                        networkStatsService.getTotalApiRequests(),
                        networkStatsService.getRateLimitedRequests(),
                        rateLimitFilter.getMaxRequestsPerMinute()
                ),
                auditLogService.getMetrics(),
                networkStatsService.getRecentRequests(),
                auditLogService.getRecentLogs()
        );
    }

    @Async("attendanceTaskExecutor")
    @EventListener
    public void onMonitorEvent(MonitorEvent event) {
        if (emitters.isEmpty()) {
            return;
        }
        MonitorSnapshotResponse snapshot = buildSnapshot();
        for (SseEmitter emitter : emitters) {
            try {
                if ("ATTENDANCE_CHANGED".equals(event.type())) {
                    emitter.send(SseEmitter.event().name("attendance-changed").data(event));
                }
                emitter.send(SseEmitter.event().name("snapshot").data(snapshot));
            } catch (Exception ex) {
                emitters.remove(emitter);
            }
        }
    }

    @Scheduled(fixedRate = 5_000)
    public void scheduledPulse() {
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
