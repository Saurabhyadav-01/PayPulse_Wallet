package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.PaymentStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_attempts",
        indexes = {
                @Index(
                        name = "idx_payment_order_created",
                        columnList = "order_id, created_at"
                ),
                @Index(
                        name = "idx_payment_wallet_created",
                        columnList = "payer_wallet_id, created_at"
                )
        })
@Check(constraints = "amount > 0")
@Getter
@Setter
@NoArgsConstructor
public class PaymentAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true,
            updatable = false, length = 40)
    private String transactionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id",
            nullable = false, updatable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payer_wallet_id",
            nullable = false, updatable = false)
    private Wallet payerWallet;

    @Positive
    @Column(nullable = false, precision = 19,
            scale = 2, updatable = false)
    private BigDecimal amount;

    @Column(nullable = false, length = 3,
            updatable = false)
    private String currency = "INR";

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "journal_id", unique = true)
    private Journal journal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(length = 255)
    private String failureReason;

    private Instant completedAt;

    @CreationTimestamp
    @Column(name = "created_at",
            nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;
}