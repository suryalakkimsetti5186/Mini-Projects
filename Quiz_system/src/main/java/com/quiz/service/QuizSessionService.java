package com.quiz.service;

import com.quiz.dto.MonitorEvent;
import com.quiz.dto.QuizSessionResponse;
import com.quiz.exception.BadRequestException;
import com.quiz.repository.QuestionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Manages concurrent student quiz sessions and server-side countdown timers using
 * thread-safe collections and a background @Scheduled expiration reaper.
 */
@Service
public class QuizSessionService {

    private final ConcurrentHashMap<String, ActiveSession> sessions = new ConcurrentHashMap<>();
    private final AtomicInteger totalStarted = new AtomicInteger(0);
    private final AtomicInteger expiredCount = new AtomicInteger(0);

    private final QuestionRepository questionRepository;
    private final AuditLogService auditLogService;
    private final ApplicationEventPublisher eventPublisher;
    private final long durationSeconds;

    public QuizSessionService(
            QuestionRepository questionRepository,
            AuditLogService auditLogService,
            ApplicationEventPublisher eventPublisher,
            @Value("${quiz.session.duration-seconds:300}") long durationSeconds
    ) {
        this.questionRepository = questionRepository;
        this.auditLogService = auditLogService;
        this.eventPublisher = eventPublisher;
        this.durationSeconds = durationSeconds;
    }

    public QuizSessionResponse startSession(String studentId, String studentName) {
        int questionCount = (int) questionRepository.count();
        if (questionCount == 0) {
            throw new BadRequestException("No quiz questions are available yet. Ask an admin to add questions.");
        }

        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(durationSeconds);
        String sessionId = UUID.randomUUID().toString().substring(0, 8);

        ActiveSession session = new ActiveSession(
                sessionId,
                studentId.trim(),
                studentName.trim(),
                questionCount,
                durationSeconds,
                now,
                expiresAt
        );
        sessions.put(sessionId, session);
        totalStarted.incrementAndGet();

        auditLogService.publish("QUIZ_SESSION", "Started session " + sessionId + " for " + session.studentId());
        eventPublisher.publishEvent(new MonitorEvent("SESSION_STARTED", session.studentId()));
        return toResponse(session, now);
    }

    public void validateAndCompleteSession(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return;
        }
        ActiveSession session = sessions.get(sessionId);
        if (session == null) {
            throw new BadRequestException("Quiz session is invalid or has already been completed.");
        }
        synchronized (session) {
            if ("EXPIRED".equals(session.status) || Instant.now().isAfter(session.expiresAt)) {
                session.status = "EXPIRED";
                sessions.remove(sessionId);
                throw new BadRequestException("Quiz time expired for this session.");
            }
            session.status = "COMPLETED";
            sessions.remove(sessionId);
        }
    }

    @Scheduled(fixedRate = 10_000)
    public void expireTimedOutSessions() {
        Instant now = Instant.now();
        boolean anyExpired = false;
        for (ActiveSession session : sessions.values()) {
            if (now.isAfter(session.expiresAt)) {
                synchronized (session) {
                    if ("ACTIVE".equals(session.status) && now.isAfter(session.expiresAt)) {
                        session.status = "EXPIRED";
                        sessions.remove(session.sessionId);
                        expiredCount.incrementAndGet();
                        anyExpired = true;
                        auditLogService.publish(
                                "TIMER_EXPIRED",
                                "Session " + session.sessionId + " (" + session.studentId + ") expired"
                        );
                    }
                }
            }
        }
        if (anyExpired) {
            eventPublisher.publishEvent(new MonitorEvent("SESSION_EXPIRED", "Expired timed-out quiz sessions"));
        }
    }

    public List<QuizSessionResponse> getActiveSessions() {
        Instant now = Instant.now();
        return sessions.values().stream()
                .filter(s -> "ACTIVE".equals(s.status) && !now.isAfter(s.expiresAt))
                .sorted(Comparator.comparing(ActiveSession::startedAt).reversed())
                .map(s -> toResponse(s, now))
                .toList();
    }

    public int getActiveSessionCount() {
        Instant now = Instant.now();
        return (int) sessions.values().stream()
                .filter(s -> "ACTIVE".equals(s.status) && !now.isAfter(s.expiresAt))
                .count();
    }

    public int getTotalStartedCount() {
        return totalStarted.get();
    }

    public int getExpiredCount() {
        return expiredCount.get();
    }

    private QuizSessionResponse toResponse(ActiveSession session, Instant now) {
        long remaining = Math.max(0L, Duration.between(now, session.expiresAt).getSeconds());
        return new QuizSessionResponse(
                session.sessionId,
                session.studentId,
                session.studentName,
                session.questionCount,
                session.durationSeconds,
                remaining,
                session.startedAt,
                session.expiresAt,
                session.status
        );
    }

    private static final class ActiveSession {
        private final String sessionId;
        private final String studentId;
        private final String studentName;
        private final int questionCount;
        private final long durationSeconds;
        private final Instant startedAt;
        private final Instant expiresAt;
        private volatile String status = "ACTIVE";

        private ActiveSession(
                String sessionId,
                String studentId,
                String studentName,
                int questionCount,
                long durationSeconds,
                Instant startedAt,
                Instant expiresAt
        ) {
            this.sessionId = sessionId;
            this.studentId = studentId;
            this.studentName = studentName;
            this.questionCount = questionCount;
            this.durationSeconds = durationSeconds;
            this.startedAt = startedAt;
            this.expiresAt = expiresAt;
        }

        private String studentId() {
            return studentId;
        }

        private Instant startedAt() {
            return startedAt;
        }
    }
}
