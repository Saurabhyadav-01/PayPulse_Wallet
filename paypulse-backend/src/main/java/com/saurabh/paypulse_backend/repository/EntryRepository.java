package com.saurabh.paypulse_backend.repository;
import java.util.*;

import com.saurabh.paypulse_backend.entity.Entry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EntryRepository
        extends JpaRepository<Entry, UUID> {

    List<Entry> findAllByJournal_IdOrderByLineNumberAsc(
            UUID journalId);

    Page<Entry> findByLedgerAccount_IdOrderByCreatedAtDesc(
            UUID ledgerAccountId,
            Pageable pageable);

    List<Entry> findByLedgerAccount_IdOrderByCreatedAtDescIdDesc(UUID ledger, Pageable page);


    Optional<Entry> findByLedgerAccount_IdAndJournal_Id(UUID ledger, UUID journal);
}
