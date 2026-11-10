package com.saurabh.paypulse_backend.service;
import com.saurabh.paypulse_backend.security.*;

import com.saurabh.paypulse_backend.enums.OutboxStatus;
import com.saurabh.paypulse_backend.enums.RefundStatus;
import com.saurabh.paypulse_backend.repository.OutboxEventRepository;
import com.saurabh.paypulse_backend.repository.RefundRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.*;

@Component
@ConditionalOnProperty(name = "paypulse.jobs", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class BackgroundJobs {
    private final RefundRepository refunds;
    private final CheckoutService checkout;
    private final OutboxEventRepository events;
    private final DeliveryService delivery;
    private final HttpClient http =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(3))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();

    @Scheduled(fixedDelay = 5000)
    public void refunds() {
        for (var id : refunds.due(RefundStatus.PENDING, Instant.now(), Pages.of(0, 20))) {
            try {
                checkout.retry(id);
            } catch (RuntimeException e) {
                log.warn("Refund {} deferred ({})", id, e.getClass().getSimpleName());
            }
        }
    }

    @Scheduled(fixedDelay = 3000)
    public void deliver() {
        var due =
                events.due(
                        OutboxStatus.PENDING,
                        OutboxStatus.PROCESSING,
                        Instant.now(),
                        Pages.of(0, 10));
        for (var id : due) {
            try {
                var job = delivery.claim(id).orElse(null);
                if (job == null) continue;
                int code = 0;
                try {
                    String timestamp = Long.toString(Instant.now().getEpochSecond());
                    String signature =
                            Secrets.sign(job.secret(), timestamp + "." + id + "." + job.payload());
                    var req =
                            HttpRequest.newBuilder(URI.create(job.url()))
                                    .timeout(Duration.ofSeconds(6))
                                    .header("Content-Type", "application/json")
                                    .header("X-PayPulse-Event", id.toString())
                                    .header("X-PayPulse-Timestamp", timestamp)
                                    .header("X-PayPulse-Signature", "v1=" + signature)
                                    .POST(HttpRequest.BodyPublishers.ofString(job.payload()))
                                    .build();
                    code = http.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
                } catch (IOException e) {
                    log.warn("Transport error for event {}", id);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                delivery.finish(job, code);
            } catch (RuntimeException e) {
                log.warn("Event {} deferred ({})", id, e.getClass().getSimpleName());
            }
        }
    }
}
