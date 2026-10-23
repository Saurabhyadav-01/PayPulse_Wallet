package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.LedgerAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface LedgerAccountRepository
        extends JpaRepository<LedgerAccount, UUID> {

    Optional<LedgerAccount> findByAccountCode(
            String accountCode);

    Optional<LedgerAccount> findByWallet_Id(
            UUID walletId);

    boolean existsByWallet_Id(UUID walletId);
}