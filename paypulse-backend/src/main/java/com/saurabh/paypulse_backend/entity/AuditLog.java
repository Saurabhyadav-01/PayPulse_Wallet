package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.PrincipalType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_log",
        indexes = {
                @Index(
                        name = "idx_audit_actor_created",
                        columnList = "actor_account_id, created_at"
                ),
                @Index(
                        name = "idx_audit_resource",
                        columnList = "resource_type, resource_id"
                ),
                @Index(
                        name = "idx_audit_trace",
                        columnList = "trace_id"
                )
        })
@Immutable
@Getter
@Setter
@NoArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_account_id",
            updatable = false)
    private Account actorAccount;

    @Column(nullable = false, length = 100,
            updatable = false)
    private String action;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_type",
            nullable = false, updatable = false, length = 20)
    private PrincipalType actorType;

    @Column(name = "actor_id", updatable = false)
    private UUID actorId;

    @Column(name = "trace_id",
            updatable = false, length = 64)
    private String traceId;

    @Column(name = "resource_type",
            nullable = false, length = 50,
            updatable = false)
    private String resourceType;

    @Column(name = "resource_id", updatable = false)
    private UUID resourceId;

    @Column(length = 45, updatable = false)
    private String ipAddress;





    @Column(length = 500, updatable = false)
    private String userAgent;

    @Column(nullable = false, updatable = false)
    private boolean successful;

    @Column(columnDefinition = "TEXT",
            updatable = false)
    private String details;

    @CreationTimestamp
    @Column(name = "created_at",
            nullable = false, updatable = false)
    private Instant createdAt;
}