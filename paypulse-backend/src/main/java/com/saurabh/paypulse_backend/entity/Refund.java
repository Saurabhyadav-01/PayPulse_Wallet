package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.RefundStatus;
import com.saurabh.paypulse_backend.enums.RefundType;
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
@Table(name = "refunds",
        indexes = {
                @Index(
                        name = "idx_refund_payment_created",
                        columnList = "payment_attempt_id, created_at"
                ),
                @Index(
                        name = "idx_refund_status_next_check",
                        columnList = "status, next_check_at"
                )
        })
@Check(constraints = "amount > 0")
@Getter
@Setter
@NoArgsConstructor
public class Refund {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true,
            updatable = false, length = 40)
    private String transactionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "payment_attempt_id",
            nullable = false, updatable = false)
    private PaymentAttempt paymentAttempt;

    @Positive
    @Column(nullable = false, precision = 19,
            scale = 2, updatable = false)
    private BigDecimal amount;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "journal_id", unique = true)
    private Journal journal;

    @Column(name = "next_check_at")
    private Instant nextCheckAt;

    @Column(nullable = false, length = 3,
            updatable = false)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RefundStatus status = RefundStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private RefundType refundType;

    @Column(length = 255)
    private String reason;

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