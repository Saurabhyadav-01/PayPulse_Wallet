package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.PrincipalType;
import com.saurabh.paypulse_backend.enums.RequestStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "request_records",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_request_principal_operation_key",
                        columnNames = {
                                "principal_type",
                                "principal_id",
                                "operation",
                                "idempotency_key"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_request_expiry",
                        columnList = "expires_at"
                )
        })
@Getter
@Setter
@NoArgsConstructor
public class RequestRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "principal_type",
            nullable = false, updatable = false, length = 20)
    private PrincipalType principalType;

    @Column(name = "principal_id",
            nullable = false, updatable = false)
    private UUID principalId;

    @Column(nullable = false, length = 100,
            updatable = false)
    private String operation;

    @Column(name = "idempotency_key",
            nullable = false, length = 100,
            updatable = false)
    private String idempotencyKey;

    @Column(nullable = false, length = 64,
            updatable = false)
    private String requestHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status = RequestStatus.PROCESSING;

    private Integer responseStatus;

    @Column(columnDefinition = "TEXT")
    private String responseBody;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;
}