package com.quiz.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "student_results")
public class StudentResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sno")
    private Integer id;

    @Column(name = "student_id", nullable = false, length = 64)
    private String studentId;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "score", nullable = false)
    private Integer score;

    @Column(name = "total_questions", nullable = false)
    private Integer totalQuestions;

    @Column(name = "quiz_date", nullable = false)
    private LocalDate quizDate;

    @Column(name = "attempted_questions", nullable = false)
    private Integer attemptedQuestions;

    public StudentResult() {
    }

    public StudentResult(
            String studentId,
            String name,
            Integer score,
            Integer totalQuestions,
            LocalDate quizDate,
            Integer attemptedQuestions
    ) {
        this.studentId = studentId;
        this.name = name;
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.quizDate = quizDate;
        this.attemptedQuestions = attemptedQuestions;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public Integer getTotalQuestions() {
        return totalQuestions;
    }

    public void setTotalQuestions(Integer totalQuestions) {
        this.totalQuestions = totalQuestions;
    }

    public LocalDate getQuizDate() {
        return quizDate;
    }

    public void setQuizDate(LocalDate quizDate) {
        this.quizDate = quizDate;
    }

    public Integer getAttemptedQuestions() {
        return attemptedQuestions;
    }

    public void setAttemptedQuestions(Integer attemptedQuestions) {
        this.attemptedQuestions = attemptedQuestions;
    }
}
