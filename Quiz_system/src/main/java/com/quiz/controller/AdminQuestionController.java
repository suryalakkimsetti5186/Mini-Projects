package com.quiz.controller;

import com.quiz.dto.AdminQuestionResponse;
import com.quiz.dto.QuestionRequest;
import com.quiz.service.AdminAuthService;
import com.quiz.service.QuestionService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/questions")
public class AdminQuestionController {

    private final QuestionService questionService;
    private final AdminAuthService adminAuthService;

    public AdminQuestionController(QuestionService questionService, AdminAuthService adminAuthService) {
        this.questionService = questionService;
        this.adminAuthService = adminAuthService;
    }

    @GetMapping
    public List<AdminQuestionResponse> getAllQuestions(HttpSession session) {
        adminAuthService.requireAdmin(session);
        return questionService.getAllAdminQuestions();
    }

    @PostMapping
    public ResponseEntity<AdminQuestionResponse> createQuestion(
            @Valid @RequestBody QuestionRequest request,
            HttpSession session
    ) {
        adminAuthService.requireAdmin(session);
        return ResponseEntity.status(HttpStatus.CREATED).body(questionService.createQuestion(request));
    }

    @DeleteMapping("/{qid}")
    public ResponseEntity<Void> deleteQuestion(@PathVariable Integer qid, HttpSession session) {
        adminAuthService.requireAdmin(session);
        questionService.deleteQuestion(qid);
        return ResponseEntity.noContent().build();
    }
}
