package com.quiz.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class QuizStartRequest {

    @NotBlank(message = "Student ID is required")
    @Size(max = 64, message = "Student ID must not exceed 64 characters")
    private String studentId;

    @NotBlank(message = "Student name is required")
    @Size(max = 120, message = "Student name must not exceed 120 characters")
    private String studentName;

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
}
