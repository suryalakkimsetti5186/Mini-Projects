package com.quiz.dto;

import java.time.Instant;

public record QuizSessionResponse(
        String sessionId,
        String studentId,
        String studentName,
        int questionCount,
        long durationSeconds,
        long remainingSeconds,
        Instant startedAt,
        Instant expiresAt,
        String status
) {
}
