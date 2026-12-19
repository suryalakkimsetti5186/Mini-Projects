package com.attendance.controller;

import com.attendance.dto.MonitorSnapshotResponse;
import com.attendance.service.LiveMonitorService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/monitor")
public class MonitorController {

    private final LiveMonitorService liveMonitorService;

    public MonitorController(LiveMonitorService liveMonitorService) {
        this.liveMonitorService = liveMonitorService;
    }

    @GetMapping("/snapshot")
    public MonitorSnapshotResponse getSnapshot() {
        return liveMonitorService.buildSnapshot();
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamMetrics() {
        return liveMonitorService.subscribe();
    }
}
