package com.quiz.controller;

import com.quiz.dto.MonitorSnapshotResponse;
import com.quiz.service.AdminAuthService;
import com.quiz.service.LiveMonitorService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/admin/monitor")
public class AdminMonitorController {

    private final LiveMonitorService liveMonitorService;
    private final AdminAuthService adminAuthService;

    public AdminMonitorController(LiveMonitorService liveMonitorService, AdminAuthService adminAuthService) {
        this.liveMonitorService = liveMonitorService;
        this.adminAuthService = adminAuthService;
    }

    @GetMapping("/snapshot")
    public MonitorSnapshotResponse getSnapshot(HttpSession session) {
        adminAuthService.requireAdmin(session);
        return liveMonitorService.buildSnapshot();
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamMetrics(HttpSession session) {
        adminAuthService.requireAdmin(session);
        return liveMonitorService.subscribe();
    }
}
