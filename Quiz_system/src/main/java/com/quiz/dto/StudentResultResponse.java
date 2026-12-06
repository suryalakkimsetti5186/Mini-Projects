package com.quiz.dto;

import java.time.LocalDate;

public record StudentResultResponse(
        Integer id,
        String studentId,
        String name,
        Integer score,
        Integer totalQuestions,
        LocalDate quizDate,
        Integer attemptedQuestions,
        Double percentage
) {
}
