package com.saurabh.paypulse_backend.controller;

import com.saurabh.paypulse_backend.dto.request.*;
import com.saurabh.paypulse_backend.dto.response.AccountResponse;
import com.saurabh.paypulse_backend.service.AccountService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AccountController {
    private final AccountService service;

    @PostMapping({"/accounts/register", "/auth/register"})
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse register(@Valid @RequestBody RegisterRequest request) {
        return service.register(request);
    }

    @GetMapping("/accounts/me")
    public AccountResponse me(Principal user) {
        return service.me(UUID.fromString(user.getName()));
    }

    @PatchMapping("/accounts/me")
    public AccountResponse rename(Principal user, @Valid @RequestBody Requests.Profile request) {
        return service.rename(UUID.fromString(user.getName()), request.displayName());
    }
}
// working good