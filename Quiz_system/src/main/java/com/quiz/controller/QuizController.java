package com.quiz.controller;

import com.quiz.dto.QuizQuestionResponse;
import com.quiz.dto.QuizSessionResponse;
import com.quiz.dto.QuizStartRequest;
import com.quiz.dto.QuizSubmissionRequest;
import com.quiz.dto.StudentResultResponse;
import com.quiz.service.QuestionService;
import com.quiz.service.QuizService;
import com.quiz.service.QuizSessionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/quiz")
public class QuizController {

    private final QuestionService questionService;
    private final QuizService quizService;
    private final QuizSessionService quizSessionService;

    public QuizController(
            QuestionService questionService,
            QuizService quizService,
            QuizSessionService quizSessionService
    ) {
        this.questionService = questionService;
        this.quizService = quizService;
        this.quizSessionService = quizSessionService;
    }

    @PostMapping("/start")
    public ResponseEntity<QuizSessionResponse> startQuiz(@Valid @RequestBody QuizStartRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(quizSessionService.startSession(request.getStudentId(), request.getStudentName()));
    }

    @GetMapping("/questions")
    public List<QuizQuestionResponse> getQuizQuestions() {
        return questionService.getQuizQuestions();
    }

    @PostMapping("/submit")
    public ResponseEntity<StudentResultResponse> submitQuiz(@Valid @RequestBody QuizSubmissionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.submitQuiz(request));
    }
}
