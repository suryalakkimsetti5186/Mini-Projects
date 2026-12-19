package com.quiz.service;

import com.quiz.dto.MonitorSnapshotResponse.SystemMetrics;
import com.quiz.dto.MonitorSnapshotResponse.ThreadMetrics;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.lang.management.RuntimeMXBean;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class SystemMetricsService {

    private static final long MB = 1024L * 1024L;
    private static final long GB = 1024L * 1024L * 1024L;

    public SystemMetrics collectSystemMetrics() {
        OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
        Runtime runtime = Runtime.getRuntime();
        RuntimeMXBean runtimeBean = ManagementFactory.getRuntimeMXBean();

        long heapUsedMb = (runtime.totalMemory() - runtime.freeMemory()) / MB;
        long heapMaxMb = runtime.maxMemory() / MB;

        double processCpuPercent = -1.0;
        double systemCpuPercent = -1.0;
        long physicalFreeMb = -1L;
        long physicalTotalMb = -1L;

        if (osBean instanceof com.sun.management.OperatingSystemMXBean sunOs) {
            processCpuPercent = toPercent(sunOs.getProcessCpuLoad());
            systemCpuPercent = toPercent(sunOs.getCpuLoad());
            physicalFreeMb = sunOs.getFreeMemorySize() / MB;
            physicalTotalMb = sunOs.getTotalMemorySize() / MB;
        }

        long diskUsableGb = 0L;
        long diskTotalGb = 0L;
        try {
            FileStore store = Files.getFileStore(Path.of(".").toAbsolutePath().normalize());
            diskUsableGb = store.getUsableSpace() / GB;
            diskTotalGb = store.getTotalSpace() / GB;
        } catch (Exception ignored) {
            // Keep 0 if OS denies FileStore inspection
        }

        return new SystemMetrics(
                osBean.getName(),
                osBean.getArch(),
                osBean.getVersion(),
                osBean.getAvailableProcessors(),
                processCpuPercent,
                systemCpuPercent,
                heapUsedMb,
                heapMaxMb,
                physicalFreeMb,
                physicalTotalMb,
                diskUsableGb,
                diskTotalGb,
                runtimeBean.getUptime() / 1000L
        );
    }

    public ThreadMetrics collectThreadMetrics(int activeSessions, int totalStarted, int expiredSessions) {
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        Map<String, Integer> stateCounts = new LinkedHashMap<>();
        for (Thread.State state : Thread.State.values()) {
            stateCounts.put(state.name(), 0);
        }

        long[] threadIds = threadBean.getAllThreadIds();
        ThreadInfo[] infos = threadBean.getThreadInfo(threadIds, 0);
        for (ThreadInfo info : infos) {
            if (info != null) {
                stateCounts.computeIfPresent(info.getThreadState().name(), (k, v) -> v + 1);
            }
        }

        return new ThreadMetrics(
                threadBean.getThreadCount(),
                threadBean.getPeakThreadCount(),
                threadBean.getDaemonThreadCount(),
                activeSessions,
                totalStarted,
                expiredSessions,
                stateCounts
        );
    }

    private double toPercent(double rawLoad) {
        if (rawLoad < 0.0 || Double.isNaN(rawLoad)) {
            return -1.0;
        }
        return BigDecimal.valueOf(rawLoad * 100.0)
                .setScale(1, RoundingMode.HALF_UP)
                .doubleValue();
    }
}
