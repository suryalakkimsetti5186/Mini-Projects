package com.quiz.controller;

import com.quiz.dto.AdminLoginRequest;
import com.quiz.service.AdminAuthService;
import com.quiz.service.AuditLogService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/admin")
public class AuthController {

    private final AdminAuthService adminAuthService;
    private final AuditLogService auditLogService;

    public AuthController(AdminAuthService adminAuthService, AuditLogService auditLogService) {
        this.adminAuthService = adminAuthService;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody AdminLoginRequest request, HttpSession session) {
        String username = adminAuthService.login(request.getUsername(), request.getPassword(), session);
        auditLogService.publish("AUTH", "Admin logged in: " + username);
        return Map.of("authenticated", true, "username", username);
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpSession session) {
        String username = adminAuthService.getCurrentAdmin(session);
        adminAuthService.logout(session);
        if (username != null) {
            auditLogService.publish("AUTH", "Admin logged out: " + username);
        }
        return Map.of("authenticated", false);
    }

    @GetMapping("/me")
    public Map<String, Object> currentSession(HttpSession session) {
        String username = adminAuthService.getCurrentAdmin(session);
        if (username == null) {
            return Map.of("authenticated", false);
        }
        return Map.of("authenticated", true, "username", username);
    }
}
