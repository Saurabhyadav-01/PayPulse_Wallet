package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.Transfer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TransferRepository extends JpaRepository<Transfer, UUID> {

    Optional<Transfer> findByTransactionId(String transactionId);

    Page<Transfer> findBySenderWallet_IdOrderByCreatedAtDesc(
            UUID senderWalletId, Pageable pageable);

    Page<Transfer> findByReceiverWallet_IdOrderByCreatedAtDesc(
            UUID receiverWalletId, Pageable pageable);

    Page<Transfer> findBySenderWallet_IdOrReceiverWallet_IdOrderByCreatedAtDesc(
            UUID senderWalletId,
            UUID receiverWalletId,
            Pageable pageable);

}