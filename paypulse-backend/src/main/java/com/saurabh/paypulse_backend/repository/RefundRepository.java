package com.saurabh.paypulse_backend.repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import com.saurabh.paypulse_backend.entity.Refund;
import com.saurabh.paypulse_backend.enums.RefundStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefundRepository
        extends JpaRepository<Refund, UUID> {

    Optional<Refund> findByTransactionId(
            String transactionId);

    Page<Refund> findByPaymentAttempt_IdOrderByCreatedAtDesc(
            UUID paymentAttemptId,
            Pageable pageable);

    List<Refund> findAllByPaymentAttempt_IdAndStatus(
            UUID paymentAttemptId,
            RefundStatus status);

    List<Refund> findByStatusAndNextCheckAtLessThanEqualOrderByNextCheckAtAsc(
            RefundStatus status,
            Instant nextCheckAt,
            Pageable pageable);

    Page<Refund>
    findByPaymentAttempt_Order_Merchant_IdOrderByCreatedAtDesc(
            UUID merchantId,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Refund a where a.id = ?1")
    Optional<Refund> lock(UUID value);


    boolean existsByPaymentAttempt_Id(UUID paymentId);


    List<Refund> findByPaymentAttempt_Order_Merchant_IdOrderByCreatedAtDescIdDesc(
            UUID merchant, Pageable page);


    @Query(
            "select r.id from Refund r where r.status = ?1 and r.nextCheckAt <= ?2 order by"
                + " r.nextCheckAt")
    List<UUID> due(RefundStatus status, Instant now, Pageable page);
}
