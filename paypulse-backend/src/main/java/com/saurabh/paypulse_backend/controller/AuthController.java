package com.saurabh.paypulse_backend.controller;

import static com.saurabh.paypulse_backend.exception.Errors.unauthorized;

import com.saurabh.paypulse_backend.dto.request.Requests.*;
import com.saurabh.paypulse_backend.dto.response.Views.Tokens;
import com.saurabh.paypulse_backend.service.AuthService;
import com.saurabh.paypulse_backend.service.CookieService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.csrf.CsrfToken;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService service;
    private final CookieService cookies;
    private final com.saurabh.paypulse_backend.service.OAuthService oauth;

    public record Link(@jakarta.validation.constraints.NotBlank String proof) {}

    @PostMapping("/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void link(java.security.Principal principal, @Valid @RequestBody Link request) {
        oauth.link(java.util.UUID.fromString(principal.getName()), request.proof());
    }

    public record CsrfResponse(String headerName, String token) {}

    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken token, HttpServletResponse response) {
        response.setHeader("Cache-Control", "no-store");
        return new CsrfResponse(token.getHeaderName(), token.getToken());
    }

    @PostMapping("/login")
    public Tokens login(@Valid @RequestBody Login request, HttpServletResponse response) {
        return cookies.attach(response, service.login(request));
    }

    @PostMapping("/refresh")
    public Tokens refresh(@CookieValue(name = CookieService.REFRESH_COOKIE, required = false) String raw,
                          HttpServletResponse response) {
        if (raw == null || raw.isBlank()) throw unauthorized();
        var session = service.rotate(raw).orElseThrow(() -> {
            cookies.clear(response);
            return unauthorized();
        });
        return cookies.attach(response, session);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@CookieValue(name = CookieService.REFRESH_COOKIE, required = false) String raw,
                       HttpServletResponse response) {
        if (raw != null && !raw.isBlank()) service.logout(raw);
        cookies.clear(response);
    }
}
// working fine.