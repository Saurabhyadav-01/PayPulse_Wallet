package com.saurabh.paypulse_backend.controller;

import com.saurabh.paypulse_backend.dto.request.Requests.*;
import com.saurabh.paypulse_backend.dto.response.Views.*;
import com.saurabh.paypulse_backend.service.CheckoutService;
import com.saurabh.paypulse_backend.service.MerchantService;
import com.saurabh.paypulse_backend.service.OutboxService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.*;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MerchantController {
    private final MerchantService merchants;
    private final CheckoutService checkout;
    private final OutboxService outbox;

    private UUID owner(Principal p) {
        return UUID.fromString(p.getName());
    }

    @PostMapping("/merchants")
    @ResponseStatus(HttpStatus.CREATED)
    public MerchantView onboard(Principal p, @Valid @RequestBody Onboard request) {
        return merchants.onboard(owner(p), request.businessName());
    }

    @PostMapping("/merchant/keys")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> issue(Principal p, @Valid @RequestBody NewKey body) {
        return merchants.newKey(owner(p), body.scope());
    }

    @GetMapping("/merchant/keys")
    public List<Map<String, Object>> keys(Principal p) {
        return merchants.listKeys(owner(p));
    }

    @DeleteMapping("/merchant/keys/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(Principal p, @PathVariable UUID id) {
        merchants.revoke(owner(p), id);
    }

    @PutMapping("/merchant/webhook")
    public Map<String, Object> webhook(Principal p, @Valid @RequestBody Destination body) {
        return merchants.configure(owner(p), body.url());
    }

    @GetMapping("/merchant/payments")
    public List<PaymentView> payments(
            Principal p,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return checkout.payments(merchants.id(owner(p)), page, size);
    }

    @GetMapping("/merchant/refunds")
    public List<RefundView> refunds(
            Principal p,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return checkout.refunds(merchants.id(owner(p)), page, size);
    }

    @GetMapping("/merchant/events")
    public List<EventView> events(
            Principal p,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return outbox.events(merchants.id(owner(p)), page, size);
    }

    @GetMapping("/merchant/events/{id}/attempts")
    public List<Map<String, Object>> attempts(Principal p, @PathVariable UUID id) {
        return outbox.attempts(merchants.id(owner(p)), id);
    }

    @PostMapping("/merchant/events/{id}/replay")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public EventView replay(Principal p, @PathVariable UUID id) {
        return outbox.replay(merchants.id(owner(p)), id);
    }
}
