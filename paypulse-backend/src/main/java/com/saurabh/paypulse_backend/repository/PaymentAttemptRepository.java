package com.saurabh.paypulse_backend.repository;
import java.util.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import com.saurabh.paypulse_backend.entity.PaymentAttempt;
import com.saurabh.paypulse_backend.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PaymentAttemptRepository
        extends JpaRepository<PaymentAttempt, UUID> {

    Optional<PaymentAttempt> findByTransactionId(
            String transactionId);

    Page<PaymentAttempt> findByOrder_IdOrderByCreatedAtDesc(
            UUID orderId,
            Pageable pageable);

    Page<PaymentAttempt> findByPayerWallet_IdOrderByCreatedAtDesc(
            UUID walletId,
            Pageable pageable);

    boolean existsByOrder_IdAndStatus(
            UUID orderId,
            PaymentStatus status);

    Page<PaymentAttempt>
    findByOrder_Merchant_IdOrderByCreatedAtDesc(
            UUID merchantId,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from PaymentAttempt a where a.id = ?1")
    Optional<PaymentAttempt> lock(UUID value);


    Optional<PaymentAttempt> findByOrder_Id(UUID id);


    List<PaymentAttempt> findByOrder_Merchant_IdOrderByCreatedAtDescIdDesc(
            UUID merchant, Pageable page);
}
