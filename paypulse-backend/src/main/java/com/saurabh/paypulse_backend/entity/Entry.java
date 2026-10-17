package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.EntryDirection;
import jakarta.persistence.*;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "entries",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_entry_journal_line",
                        columnNames = {
                                "journal_id",
                                "line_number"
                        }
                )
        },
        indexes = {
                @Index(
                        name = "idx_entry_ledger_created",
                        columnList = "ledger_account_id, created_at"
                ),
                @Index(
                        name = "idx_entry_journal",
                        columnList = "journal_id"
                )
        })
@Check(constraints = "amount > 0")
@Immutable
@Getter
@Setter
@NoArgsConstructor
public class Entry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "journal_id",
            nullable = false, updatable = false)
    private Journal journal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ledger_account_id",
            nullable = false, updatable = false)
    private LedgerAccount ledgerAccount;

    @Column(name = "line_number",
            nullable = false, updatable = false)
    private Integer lineNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    private EntryDirection direction;

    @Positive
    @Column(nullable = false, precision = 19,
            scale = 2, updatable = false)
    private BigDecimal amount;

    @CreationTimestamp
    @Column(name = "created_at",
            nullable = false, updatable = false)
    private Instant createdAt;
}