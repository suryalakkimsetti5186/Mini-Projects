package com.quiz.controller;

import com.quiz.dto.StudentResultResponse;
import com.quiz.service.AdminAuthService;
import com.quiz.service.QuizService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/admin/results")
public class AdminResultController {

    private final QuizService quizService;
    private final AdminAuthService adminAuthService;

    public AdminResultController(QuizService quizService, AdminAuthService adminAuthService) {
        this.quizService = quizService;
        this.adminAuthService = adminAuthService;
    }

    @GetMapping
    public List<StudentResultResponse> getResults(
            @RequestParam(required = false) String studentId,
            HttpSession session
    ) {
        adminAuthService.requireAdmin(session);
        return quizService.getResults(studentId);
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportResultsCsv(
            @RequestParam(required = false) String studentId,
            HttpSession session
    ) {
        adminAuthService.requireAdmin(session);
        String csv = quizService.exportResultsCsv(studentId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"student-results.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }
}
