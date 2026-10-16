package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.FundingStatus;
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
@Table(name = "funding",
        // Composite Index pehle wallet_id aur phir created_at ke according index entries organize karta hai.
// Isse wallet ki date-wise funding history jaldi fetch hoti hai, its like book ka index page.
        indexes = {
                @Index(name = "idx_funding_wallet_created",
//                        wallet_ID table k column se le rha h, and table me woh F_Key h
                        columnList = "wallet_id, created_at")
        })
@Check(constraints = "amount > 0")
@Getter
@Setter
@NoArgsConstructor
public class Funding {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wallet_id", nullable = false)
    private Wallet wallet;

    @Positive
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(nullable = false, unique = true,
            updatable = false, length = 40)
    private String transactionId;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "journal_id", unique = true)
    private Journal journal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FundingStatus status = FundingStatus.PENDING;

    @Column(name = "reference_id", unique = true, length = 100)
//    referenceId payment gateway ya external banking system se aayegi.
    private String referenceId;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    @Version
    private Long version;
}