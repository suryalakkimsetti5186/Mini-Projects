package com.quiz.service;

import com.quiz.exception.InvalidCredentialsException;
import com.quiz.exception.UnauthorizedException;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AdminAuthService {

    public static final String ADMIN_SESSION_KEY = "ADMIN_USER";

    private static final Map<String, String> ADMIN_USERS = Map.of(
            "surya", "2007",
            "harika", "2006",
            "navya", "2007"
    );

    public String login(String username, String password, HttpSession session) {
        String normalizedUser = username == null ? "" : username.trim();
        String expectedPassword = ADMIN_USERS.get(normalizedUser);
        if (expectedPassword == null || !expectedPassword.equals(password)) {
            throw new InvalidCredentialsException("Invalid Username or Password");
        }
        session.setAttribute(ADMIN_SESSION_KEY, normalizedUser);
        return normalizedUser;
    }

    public void logout(HttpSession session) {
        if (session != null) {
            session.invalidate();
        }
    }

    public String getCurrentAdmin(HttpSession session) {
        if (session == null) {
            return null;
        }
        Object admin = session.getAttribute(ADMIN_SESSION_KEY);
        return admin instanceof String name ? name : null;
    }

    public String requireAdmin(HttpSession session) {
        String admin = getCurrentAdmin(session);
        if (admin == null) {
            throw new UnauthorizedException("Admin login required");
        }
        return admin;
    }
}
