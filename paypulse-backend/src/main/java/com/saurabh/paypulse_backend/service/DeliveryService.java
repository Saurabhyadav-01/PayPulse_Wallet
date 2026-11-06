package com.saurabh.paypulse_backend.service;
import com.saurabh.paypulse_backend.security.*;

import com.saurabh.paypulse_backend.entity.DeliveryAttempt;
import com.saurabh.paypulse_backend.entity.OutboxEvent;
import com.saurabh.paypulse_backend.enums.DeliveryStatus;
import com.saurabh.paypulse_backend.enums.MerchantStatus;
import com.saurabh.paypulse_backend.enums.OutboxStatus;
import com.saurabh.paypulse_backend.repository.DeliveryAttemptRepository;
import com.saurabh.paypulse_backend.repository.OutboxEventRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class DeliveryService {
    private final com.saurabh.paypulse_backend.repository.WebhookDestinationRepository destinations;
    private final OutboxEventRepository events;
    private final DeliveryAttemptRepository attempts;
    private final MerchantService merchants;
    private final Secrets secrets;

    public record Job(UUID id, UUID lease, String url, String payload, String secret) {
        public String toString() {
            return "Webhook job " + id;
        }
    }

    public Optional<Job> claim(UUID id) {
        var e = events.lock(id).orElseThrow();
        Instant now = Instant.now();
        boolean stale = e.getStatus() == OutboxStatus.PROCESSING && !e.getLeaseUntil().isAfter(now);
        if (!stale
                && (e.getStatus() != OutboxStatus.PENDING || e.getNextAttemptAt().isAfter(now))) {
            return Optional.empty();
        }
        if (stale) {
            finishAttempt(e, 0);
            clearLease(e);
            if (e.getAttemptCount() % 5 == 0) {
                e.setStatus(OutboxStatus.FAILED);
                e.setLastError("Delivery lease expired");
                return Optional.empty();
            }
        }
        var dest = destinations.findByMerchant_IdAndActiveTrue(e.getMerchant().getId()).orElse(null);
        UUID m = e.getMerchant().getId();
        if (dest == null
                || !dest.isActive()
                || !dest.getMerchant().getId().equals(m)
                || !merchants.approved(m, dest.getUrl())
                || e.getMerchant().getStatus() != MerchantStatus.ACTIVE) {
            e.setStatus(OutboxStatus.FAILED);
            e.setLastError("Destination not approved or no longer active");
            return Optional.empty();
        }
        e.setStatus(OutboxStatus.PROCESSING);
        e.setAttemptCount(e.getAttemptCount() + 1);
        e.setLeaseUntil(now.plusSeconds(30));
        e.setLeaseToken(UUID.randomUUID());
        DeliveryAttempt a = new DeliveryAttempt();
        a.setAttemptedAt(now);
        a.setProcessingStartedAt(now);
        a.setLeaseToken(e.getLeaseToken());
        a.setAttemptNumber(e.getAttemptCount());
        a.setOutboxEvent(e);
        a.setWebhookDestination(dest);
        a.setStatus(DeliveryStatus.PROCESSING);
        a.setLeaseUntil(e.getLeaseUntil());
        attempts.save(a);
        return Optional.of(
                new Job(
                        id,
                        e.getLeaseToken(),
                        dest.getUrl(),
                        e.getPayload(),
                        secrets.open(dest.getSecretEncrypted(), "callback:" + m)));
    }

    private void clearLease(OutboxEvent e) {
        e.setLeaseToken(null);
        e.setLeaseUntil(null);
    }

    private boolean finishAttempt(OutboxEvent e, int code) {
        var a =
                attempts.findByOutboxEvent_IdAndAttemptNumber(e.getId(), e.getAttemptCount())
                        .orElseThrow();
        boolean ok = code >= 200 && code < 300;
        a.setStatus(ok ? DeliveryStatus.SUCCESS : DeliveryStatus.FAILED);
        a.setHttpStatus(code);
        a.setCompletedAt(Instant.now());
        return ok;
    }

    public void finish(Job job, int code) {
        var e = events.lock(job.id()).orElseThrow();
        if (!job.lease().equals(e.getLeaseToken())) return;
        clearLease(e);
        if (finishAttempt(e, code)) {
            e.setStatus(OutboxStatus.PROCESSED);
            e.setProcessedAt(Instant.now());
            e.setLastError(null);
        } else {
            int index = e.getAttemptCount() % 5;
            e.setLastError(code == 0 ? "Transport error" : "HTTP " + code);
            e.setStatus(index == 0 ? OutboxStatus.FAILED : OutboxStatus.PENDING);
            e.setNextAttemptAt(Instant.now().plusSeconds(5L << index));
        }
    }
}
