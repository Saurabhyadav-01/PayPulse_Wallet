package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.AuthProvider;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "auth_identities",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_provider_identity",
                        columnNames = {
                                "provider",
                                "provider_user_id"
                        }
                ),
                @UniqueConstraint(
                        name = "uk_account_provider",
                        columnNames = {
                                "account_id",
                                "provider"
                        }
                )
        })
@Getter
@Setter
@NoArgsConstructor
public class AuthIdentity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id",
            nullable = false, updatable = false)
    private Account account;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private AuthProvider provider;

    @Column(name = "provider_user_id",
            nullable = false, updatable = false,
            length = 255)
    private String providerUserId;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}