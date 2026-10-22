package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.DeliveryStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "delivery_attempts",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_delivery_event_destination_attempt",
                        columnNames = {
                                "outbox_event_id",
                                "webhook_destination_id",
                                "attempt_number"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_delivery_status_next_attempt",
                        columnList = "status, next_attempt_at"
                ),
                @Index(
                        name = "idx_delivery_status_lease",
                        columnList = "status, lease_until"
                )
        })
@Getter
@Setter
@NoArgsConstructor
public class DeliveryAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "lease_token")
    private UUID leaseToken;

    @Column(name = "lease_until")
    private Instant leaseUntil;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "outbox_event_id",
            nullable = false, updatable = false)
    private OutboxEvent outboxEvent;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "webhook_destination_id",
            nullable = false, updatable = false)
    private WebhookDestination webhookDestination;

    @Column(name = "attempt_number",
            nullable = false, updatable = false)
    private int attemptNumber = 1;


    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DeliveryStatus status = DeliveryStatus.PENDING;

    private Integer httpStatus;

    @Column(length = 500)
    private String errorMessage;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt = Instant.now();

    private Instant processingStartedAt;

    private Instant attemptedAt;

    private Instant completedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;
}