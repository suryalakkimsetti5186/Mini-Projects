package com.quiz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;

public class QuizSubmissionRequest {

    @NotBlank(message = "Student ID is required")
    @Size(max = 64, message = "Student ID must not exceed 64 characters")
    private String studentId;

    @NotBlank(message = "Student name is required")
    @Size(max = 120, message = "Student name must not exceed 120 characters")
    private String studentName;

    @NotNull(message = "Answers map is required")
    private Map<Integer, String> answers;

    private String sessionId;

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public Map<Integer, String> getAnswers() {
        return answers;
    }

    public void setAnswers(Map<Integer, String> answers) {
        this.answers = answers;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }
}
