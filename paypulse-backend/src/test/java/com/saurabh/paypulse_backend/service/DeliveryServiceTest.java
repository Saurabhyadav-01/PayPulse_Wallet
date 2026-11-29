package com.saurabh.paypulse_backend.service;

import com.saurabh.paypulse_backend.entity.*;
import com.saurabh.paypulse_backend.enums.*;
import com.saurabh.paypulse_backend.repository.*;
import com.saurabh.paypulse_backend.security.Secrets;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Instant;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceTest {
    @Mock WebhookDestinationRepository destinations;
    @Mock OutboxEventRepository events;
    @Mock DeliveryAttemptRepository attempts;
    @Mock MerchantService merchants;
    @Mock Secrets secrets;
    @InjectMocks DeliveryService service;

    private final OutboxEvent event = new OutboxEvent();
    private final UUID id = UUID.randomUUID();
    private final Merchant merchant = new Merchant();

    @BeforeEach
    void setup() {
        merchant.setId(UUID.randomUUID());
        merchant.setStatus(MerchantStatus.ACTIVE);
        event.setId(id);
        event.setMerchant(merchant);
        event.setStatus(OutboxStatus.PENDING);
        event.setNextAttemptAt(Instant.EPOCH);
        when(events.lock(id)).thenReturn(Optional.of(event));
    }

    @Test
    void unconfiguredDestinationDoesNotSend() {
        assertThat(service.claim(id)).isEmpty();
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
        verifyNoInteractions(attempts, secrets);
    }

    @Test
    void onlyOneWorkerCanClaimAnApprovedDestination() {
        var dest = new WebhookDestination();
        dest.setMerchant(merchant);
        dest.setUrl("https://example.org/webhook");
        dest.setSecretEncrypted("sealed");
        when(destinations.findByMerchant_IdAndActiveTrue(merchant.getId())).thenReturn(Optional.of(dest));
        when(merchants.approved(merchant.getId(), dest.getUrl())).thenReturn(true);
        when(secrets.open("sealed", "callback:" + merchant.getId())).thenReturn("test-secret");
        var job = service.claim(id).orElseThrow();
        assertThat(job.lease()).isNotNull().isEqualTo(event.getLeaseToken());
        assertThat(job.toString()).doesNotContain("test-secret");
        assertThat(service.claim(id)).isEmpty();
        verify(attempts).save(any(DeliveryAttempt.class));
    }

    @Test
    void expiredWorkerCannotOverwriteANewerLease() {
        event.setStatus(OutboxStatus.PROCESSING);
        var current = UUID.randomUUID();
        event.setLeaseToken(current);
        service.finish(new DeliveryService.Job(id, UUID.randomUUID(), "", "", ""), 200);
        assertThat(event.getLeaseToken()).isEqualTo(current);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PROCESSING);
        verifyNoInteractions(attempts);
    }

    @ParameterizedTest
    @CsvSource({"200,1,PROCESSED", "204,2,PROCESSED", "302,1,PENDING", "503,4,PENDING", "0,5,FAILED"})
    void deliveryStatusAndRetryBudget(int code, int attemptNumber, OutboxStatus expected) {
        var attempt = new DeliveryAttempt();
        var lease = UUID.randomUUID();
        event.setLeaseToken(lease);
        event.setStatus(OutboxStatus.PROCESSING);
        event.setAttemptCount(attemptNumber);
        when(attempts.findByOutboxEvent_IdAndAttemptNumber(id, attemptNumber)).thenReturn(Optional.of(attempt));
        var before = Instant.now();
        service.finish(new DeliveryService.Job(id, lease, "", "", ""), code);
        assertThat(event.getStatus()).isEqualTo(expected);
        assertThat(event.getLeaseToken()).isNull();
        assertThat(attempt.getCompletedAt()).isNotNull();
        assertThat(attempt.getHttpStatus()).isEqualTo(code);
        if (expected == OutboxStatus.PENDING) assertThat(event.getNextAttemptAt()).isAfter(before);
        if (expected == OutboxStatus.PROCESSED) assertThat(event.getProcessedAt()).isNotNull();
    }
}
