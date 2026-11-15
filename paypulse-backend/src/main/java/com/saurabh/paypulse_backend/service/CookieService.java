package com.saurabh.paypulse_backend.service;

import com.saurabh.paypulse_backend.dto.response.Views.Tokens;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class CookieService {
    public static final String REFRESH_COOKIE = "PP_REFRESH";
    private final boolean secure;

    public CookieService(@Value("${paypulse.cookie-secure}") boolean secure) {
        this.secure = secure;
    }

    public Tokens attach(HttpServletResponse response, AuthService.IssuedSession session) {
        long remaining = Duration.between(Instant.now(), session.expiresAt()).toSeconds();
        write(response, session.refreshToken(), Math.max(0, remaining));
        return session.tokens();
    }

    public void clear(HttpServletResponse response) {
        write(response, "", 0);
    }

    private void write(HttpServletResponse response, String raw, long maxAge) {
        var cookie = ResponseCookie.from(REFRESH_COOKIE, raw)
                .path("/api/v1/auth")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
    }
}
