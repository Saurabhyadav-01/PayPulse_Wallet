package com.saurabh.paypulse_backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "refresh_tokens",
        indexes = {
                @Index(
                        name = "idx_refresh_account",
                        columnList = "account_id"
                ),
                @Index(
                        name = "idx_refresh_family",
                        columnList = "family_id"
                ),
                @Index(
                        name = "idx_refresh_expiry",
                        columnList = "expires_at"
                )
        })
@Getter
@Setter
@NoArgsConstructor
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id",
            nullable = false, updatable = false)
    private Account account;

    @Column(nullable = false, unique = true,
            length = 64, updatable = false)
    private String tokenHash;

    @Column(name = "family_id",
            nullable = false, updatable = false)
    private UUID familyId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "replaced_by_id", unique = true)
    private RefreshToken replacedBy;

    @Column(nullable = false)
    private boolean revoked = false;

    private Instant revokedAt;

    private Instant usedAt;

    @Column(name = "expires_at",
            nullable = false, updatable = false)
    private Instant expiresAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private Long version;
}