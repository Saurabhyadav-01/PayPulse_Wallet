package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.Journal;
import com.saurabh.paypulse_backend.enums.JournalReferenceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface JournalRepository
        extends JpaRepository<Journal, UUID> {

    Optional<Journal> findByReferenceTypeAndReferenceId(
            JournalReferenceType referenceType,
            UUID referenceId);

    List<Journal> findAllByReversalOf_Id(UUID journalId);

    boolean existsByReferenceTypeAndReferenceId(
            JournalReferenceType referenceType,
            UUID referenceId);
}