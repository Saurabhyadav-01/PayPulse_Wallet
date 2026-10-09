package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.Wallet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    Optional<Wallet> findByAccount_Id(UUID accountId);

    boolean existsByAccount_Id(UUID accountId);
}
