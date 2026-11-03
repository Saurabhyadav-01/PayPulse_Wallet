package com.saurabh.paypulse_backend.controller;

import static com.saurabh.paypulse_backend.enums.PrincipalType.ACCOUNT;
import static com.saurabh.paypulse_backend.service.IdempotencyService.Result.created;

import com.saurabh.paypulse_backend.dto.request.FundingRequest;
import com.saurabh.paypulse_backend.dto.request.Requests.TransferRequest;
import com.saurabh.paypulse_backend.dto.response.Views.*;
import com.saurabh.paypulse_backend.service.IdempotencyService;
import com.saurabh.paypulse_backend.service.WalletService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.JsonNode;

import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class WalletController {
    private final WalletService wallets;
    private final IdempotencyService once;

    @GetMapping("/wallet")
    public Balance balance(Principal user) {
        return wallets.balance(UUID.fromString(user.getName()));
    }

    @GetMapping("/recipients/{handle}")
    public Recipient recipient(@PathVariable String handle) {
        return wallets.recipient(handle);
    }

    @PostMapping("/wallet/recharges")
    public ResponseEntity<JsonNode> recharge(
            Principal user,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody FundingRequest request) {
        UUID owner = UUID.fromString(user.getName());
        return once.run(
                ACCOUNT,
                owner,
                "RECHARGE",
                key,
                request,
                () -> created(wallets.recharge(owner, request.amount())));
    }

    @PostMapping("/transfers")
    public ResponseEntity<JsonNode> transfer(
            Principal user,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody TransferRequest request) {
        UUID owner = UUID.fromString(user.getName());
        return once.run(
                ACCOUNT,
                owner,
                "TRANSFER",
                key,
                request,
                () -> created(wallets.transfer(owner, request)));
    }

    @GetMapping("/transactions")
    public List<Movement> history(
            Principal user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return wallets.history(UUID.fromString(user.getName()), page, size);
    }

    @GetMapping("/transactions/{id}")
    public Movement detail(Principal user, @PathVariable UUID id) {
        return wallets.detail(UUID.fromString(user.getName()), id);
    }
}
