package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.OrderStatus;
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

@Entity(name = "PayOrder")
@Table(name = "orders",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_merchant_order",
                        columnNames = {
                                "merchant_id",
                                "merchant_order_id"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_order_merchant_created",
                        columnList = "merchant_id, created_at"
                ),
                @Index(
                        name = "idx_order_status_expiry",
                        columnList = "status, expires_at"
                )
        })
@Check(constraints = "amount > 0")
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "merchant_id",
            nullable = false, updatable = false)
    private Merchant merchant;

    @Column(name = "merchant_order_id",
            nullable = false, updatable = false, length = 100)
    private String merchantOrderId;

    @Positive
    @Column(nullable = false, precision = 19,
            scale = 2, updatable = false)
    private BigDecimal amount;

    @Column(nullable = false, length = 3,
            updatable = false)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status = OrderStatus.CREATED;

    @Column(name = "checkout_token_digest",
            nullable = false, unique = true,
            updatable = false, length = 64)
    private String checkoutTokenDigest;

    @Column(length = 255)
    private String description;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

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