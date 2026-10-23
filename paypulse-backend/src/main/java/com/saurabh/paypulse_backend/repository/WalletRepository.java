package com.saurabh.paypulse_backend.repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import com.saurabh.paypulse_backend.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    Optional<Wallet> findByAccount_Id(UUID accountId);

    boolean existsByAccount_Id(UUID accountId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Wallet a where a.account.id = ?1")
    Optional<Wallet> lock(UUID value);
}
