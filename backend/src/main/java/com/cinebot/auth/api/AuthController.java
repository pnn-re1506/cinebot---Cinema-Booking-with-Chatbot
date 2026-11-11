package com.cinebot.auth.api;

import com.cinebot.auth.application.AuthService;
import com.cinebot.auth.application.IssuedSession;
import com.cinebot.common.security.RefreshCookieSettings;
import com.cinebot.user.api.MeResponses;
import com.cinebot.user.application.NewCustomer;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {

    private final AuthService authService;
    private final RefreshCookieSettings cookies;

    public AuthController(AuthService authService, RefreshCookieSettings cookies) {
        this.authService = authService;
        this.cookies = cookies;
    }

    @PostMapping(path = "/api/auth/register", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest body, HttpServletRequest request) {
        IssuedSession session = authService.register(
                new NewCustomer(body.email(), body.password(), body.fullName(), body.phone(), body.preferredLocale()),
                request.getRemoteAddr(),
                request.getHeader(HttpHeaders.USER_AGENT));
        return authenticated(session, HttpStatus.CREATED);
    }

    @PostMapping(path = "/api/auth/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest body, HttpServletRequest request) {
        IssuedSession session = authService.login(
                body.email(),
                body.password(),
                request.getRemoteAddr(),
                request.getHeader(HttpHeaders.USER_AGENT));
        return authenticated(session, HttpStatus.OK);
    }

    @PostMapping("/api/auth/refresh")
    public ResponseEntity<AuthResponse> refresh(HttpServletRequest request) {
        IssuedSession session = authService.refresh(
                readCookie(request),
                request.getRemoteAddr(),
                request.getHeader(HttpHeaders.USER_AGENT));
        return authenticated(session, HttpStatus.OK);
    }

    @PostMapping("/api/auth/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        authService.logout(readCookie(request));
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, AuthCookies.clear(cookies).toString())
                .build();
    }

    private ResponseEntity<AuthResponse> authenticated(IssuedSession session, HttpStatus status) {
        AuthResponse body = new AuthResponse(
                session.accessToken(),
                "Bearer",
                session.expiresIn(),
                MeResponses.from(session.user()));
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, AuthCookies.issue(cookies, session.refreshToken()).toString())
                .body(body);
    }

    private String readCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (this.cookies.name().equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
