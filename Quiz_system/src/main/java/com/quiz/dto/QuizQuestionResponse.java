package com.quiz.dto;

public record QuizQuestionResponse(
        Integer qid,
        String questionText,
        String option1,
        String option2,
        String option3,
        String option4
) {
}
