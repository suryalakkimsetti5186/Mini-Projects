package com.attendance.service;

import com.attendance.dto.MonitorSnapshotResponse.NetworkRequestEntry;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class NetworkStatsService {

    private static final int MAX_RECENT_REQUESTS = 25;

    private final AtomicLong totalApiRequests = new AtomicLong(0);
    private final AtomicLong rateLimitedRequests = new AtomicLong(0);
    private final ConcurrentLinkedDeque<NetworkRequestEntry> recentRequests = new ConcurrentLinkedDeque<>();

    public void recordRequest(String clientIp, String method, String path, int status, long durationMs) {
        totalApiRequests.incrementAndGet();
        recentRequests.addFirst(new NetworkRequestEntry(
                Instant.now().toString(),
                clientIp,
                method,
                path,
                status,
                durationMs
        ));
        while (recentRequests.size() > MAX_RECENT_REQUESTS) {
            recentRequests.pollLast();
        }
    }

    public void recordRateLimited() {
        rateLimitedRequests.incrementAndGet();
    }

    public long getTotalApiRequests() {
        return totalApiRequests.get();
    }

    public long getRateLimitedRequests() {
        return rateLimitedRequests.get();
    }

    public List<NetworkRequestEntry> getRecentRequests() {
        return new ArrayList<>(recentRequests);
    }
}
