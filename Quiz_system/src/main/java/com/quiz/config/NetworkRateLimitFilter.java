package com.quiz.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.quiz.service.AuditLogService;
import com.quiz.service.NetworkStatsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Network-layer sliding-window rate limiter and request telemetry filter.
 */
@Component
public class NetworkRateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MS = 60_000L;

    private final ConcurrentHashMap<String, Deque<Long>> requestTimestampsByIp = new ConcurrentHashMap<>();
    private final NetworkStatsService networkStatsService;
    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;
    private final int maxRequestsPerMinute;

    public NetworkRateLimitFilter(
            NetworkStatsService networkStatsService,
            AuditLogService auditLogService,
            ObjectMapper objectMapper,
            @Value("${quiz.network.rate-limit-per-minute:30}") int maxRequestsPerMinute
    ) {
        this.networkStatsService = networkStatsService;
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
        this.maxRequestsPerMinute = maxRequestsPerMinute;
    }

    public int getMaxRequestsPerMinute() {
        return maxRequestsPerMinute;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!path.startsWith("/api/") || path.equals("/api/admin/monitor/stream")) {
            filterChain.doFilter(request, response);
            return;
        }

        long startNs = System.nanoTime();
        String clientIp = resolveClientIp(request);

        if (isRateLimitedEndpoint(request.getMethod(), path) && isLimitExceeded(clientIp)) {
            networkStatsService.recordRateLimited();
            auditLogService.publish("NETWORK", "Rate limit exceeded from IP " + clientIp + " on " + path);
            writeRateLimitError(response);
            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            networkStatsService.recordRequest(clientIp, request.getMethod(), path, HttpStatus.TOO_MANY_REQUESTS.value(), durationMs);
            return;
        }

        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = (System.nanoTime() - startNs) / 1_000_000L;
            networkStatsService.recordRequest(clientIp, request.getMethod(), path, response.getStatus(), durationMs);
        }
    }

    private boolean isRateLimitedEndpoint(String method, String path) {
        return "POST".equalsIgnoreCase(method)
                && (path.equals("/api/auth/admin/login")
                || path.equals("/api/quiz/start")
                || path.equals("/api/quiz/submit"));
    }

    private boolean isLimitExceeded(String clientIp) {
        long now = System.currentTimeMillis();
        Deque<Long> timestamps = requestTimestampsByIp.computeIfAbsent(clientIp, k -> new ArrayDeque<>());
        synchronized (timestamps) {
            while (!timestamps.isEmpty() && now - timestamps.peekFirst() > WINDOW_MS) {
                timestamps.pollFirst();
            }
            if (timestamps.size() >= maxRequestsPerMinute) {
                return true;
            }
            timestamps.addLast(now);
            return false;
        }
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void writeRateLimitError(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("status", HttpStatus.TOO_MANY_REQUESTS.value());
        body.put("error", HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase());
        body.put("message", "Too many requests from your IP. Please wait a minute and try again.");
        objectMapper.writeValue(response.getWriter(), body);
    }
}
