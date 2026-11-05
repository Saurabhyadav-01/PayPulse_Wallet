package com.saurabh.paypulse_backend.controller;

import static com.saurabh.paypulse_backend.enums.PrincipalType.*;
import static com.saurabh.paypulse_backend.service.IdempotencyService.Result.created;

import com.saurabh.paypulse_backend.dto.request.Requests.*;
import com.saurabh.paypulse_backend.dto.response.Views.*;
import com.saurabh.paypulse_backend.security.Secrets;
import com.saurabh.paypulse_backend.service.CheckoutService;
import com.saurabh.paypulse_backend.service.IdempotencyService;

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
public class CheckoutController {
    private final CheckoutService service;
    private final IdempotencyService once;

    @PostMapping("/orders")
    public ResponseEntity<JsonNode> create(
            Principal principal,
            @Valid @RequestBody NewOrder order,
            @RequestHeader("Idempotency-Key") String key) {
        UUID m = UUID.fromString(principal.getName());
        return once.run(MERCHANT, m, "ORDER", key, order, () -> created(service.create(m, order)));
    }

    @GetMapping("/orders/{id}")
    public OrderView order(Principal principal, @PathVariable UUID id) {
        return service.order(UUID.fromString(principal.getName()), id);
    }

    @GetMapping("/checkout/{token}")
    public Map<String, Object> preview(@PathVariable String token) {
        return service.checkout(token);
    }

    @PostMapping("/checkout/{token}/payments")
    public ResponseEntity<JsonNode> pay(
            Principal user,
            @PathVariable String token,
            @RequestHeader("Idempotency-Key") String key) {
        UUID payer = UUID.fromString(user.getName());
        return once.run(
                ACCOUNT,
                payer,
                "PAY",
                key,
                Secrets.hash(token),
                () -> created(service.pay(payer, token)));
    }

    @GetMapping("/payments/{id}")
    public PaymentView payment(Principal principal, @PathVariable UUID id) {
        return service.payment(UUID.fromString(principal.getName()), id);
    }

    @PostMapping("/payments/{id}/refunds")
    public ResponseEntity<JsonNode> refund(
            Principal principal,
            @PathVariable UUID id,
            @Valid @RequestBody RefundRequest body,
            @RequestHeader("Idempotency-Key") String key) {
        UUID m = UUID.fromString(principal.getName());
        return once.run(
                MERCHANT,
                m,
                "REFUND",
                key,
                List.of(id, body.mode()),
                () -> service.refund(m, id, body.mode()));
    }

    @GetMapping("/refunds/{id}")
    public RefundView refundById(Principal principal, @PathVariable UUID id) {
        return service.getRefund(UUID.fromString(principal.getName()), id);
    }
}
