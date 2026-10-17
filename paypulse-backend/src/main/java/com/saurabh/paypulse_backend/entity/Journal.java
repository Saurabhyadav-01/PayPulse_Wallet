package com.saurabh.paypulse_backend.entity;

import com.saurabh.paypulse_backend.enums.JournalReferenceType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "journals",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_journal_reference",
                        columnNames = {
                                "reference_type",
                                "reference_id"
                        })
        })
@Immutable
@Getter
@Setter
@NoArgsConstructor
public class Journal {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "reference_id",
            nullable = false, updatable = false)
    private UUID referenceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "reference_type",
            nullable = false, updatable = false)
    private JournalReferenceType referenceType;

    @Column(nullable = false, length = 3,
            updatable = false)
    private String currency = "INR";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reversal_of_id", updatable = false)
    private Journal reversalOf;

    @Column(length = 255, updatable = false)
    private String description;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
}