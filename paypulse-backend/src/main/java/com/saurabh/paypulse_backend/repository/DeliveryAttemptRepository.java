package com.saurabh.paypulse_backend.repository;
import java.util.*;

import com.saurabh.paypulse_backend.entity.DeliveryAttempt;
import com.saurabh.paypulse_backend.enums.DeliveryStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface DeliveryAttemptRepository
        extends JpaRepository<DeliveryAttempt, UUID> {

    List<DeliveryAttempt>
    findByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
            DeliveryStatus status,
            Instant nextAttemptAt,
            Pageable pageable);



    List<DeliveryAttempt>
    findAllByOutboxEvent_Id(UUID outboxEventId);

    boolean existsByOutboxEvent_IdAndWebhookDestination_IdAndStatus(
            UUID outboxEventId,
            UUID webhookDestinationId,
            DeliveryStatus status);

    List<DeliveryAttempt> findByStatusAndLeaseUntilLessThanEqual(
            DeliveryStatus status,
            Instant leaseUntil,
            Pageable pageable);

    List<DeliveryAttempt> findByOutboxEvent_IdOrderByAttemptNumberDesc(UUID eventId);


    Optional<DeliveryAttempt> findByOutboxEvent_IdAndAttemptNumber(UUID eventId, int attempt);
}
