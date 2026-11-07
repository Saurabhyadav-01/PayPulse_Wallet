package com.saurabh.paypulse_backend.controller;

import static com.saurabh.paypulse_backend.exception.Errors.*;

import com.saurabh.paypulse_backend.dto.request.Requests.ChangeStatus;
import com.saurabh.paypulse_backend.dto.response.AccountResponse;
import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.repository.AccountRepository;
import com.saurabh.paypulse_backend.repository.AuditLogRepository;
import com.saurabh.paypulse_backend.repository.RefreshTokenRepository;
import com.saurabh.paypulse_backend.service.AuditService;
import com.saurabh.paypulse_backend.service.Pages;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@Transactional
public class AdminController {
    private final AccountRepository accounts;
    private final AuditLogRepository audit;
    private final AuditService recorder;
    private final RefreshTokenRepository tokens;

    @GetMapping("/accounts")
    public List<AccountResponse> accounts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return accounts.findAll(Pages.of(page, size).withSort(Sort.by("id"))).stream()
                .map(AccountResponse::from)
                .toList();
    }

    @GetMapping("/operations")
    public List<Map<String, Object>> logs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return audit
                .findAll(Pages.of(page, size).withSort(Sort.by("createdAt", "id").descending()))
                .stream()
                .map(
                        a ->
                                Map.<String, Object>of(
                                        "action",
                                        a.getAction(),
                                        "traceId",
                                        a.getTraceId(),
                                        "resourceType",
                                        a.getResourceType(),
                                        "resourceId",
                                        a.getResourceId(),
                                        "result",
                                        a.isSuccessful(),
                                        "time",
                                        a.getCreatedAt(),
                                        "principalType",
                                        a.getActorType()))
                .toList();
    }

    @PatchMapping("/accounts/{id}/status")
    public AccountResponse update(
            Principal principal, @PathVariable UUID id, @Valid @RequestBody ChangeStatus body) {
        UUID actor = UUID.fromString(principal.getName());
        if (actor.equals(id) || body.status() == AccountStatus.CLOSED) throw forbidden();
        var a = accounts.lock(id).orElseThrow(() -> missing());
        if (a.getStatus() == AccountStatus.CLOSED) throw conflict("Closed account");
        a.setStatus(body.status());
        if (body.status() != AccountStatus.ACTIVE) {
            tokens.findByAccount_IdAndRevokedFalse(id).forEach(t -> t.setRevoked(true));
        }
        recorder.status(accounts.getReferenceById(actor), id, body.status().name(), body.reason());
        return AccountResponse.from(a);
    }
}
