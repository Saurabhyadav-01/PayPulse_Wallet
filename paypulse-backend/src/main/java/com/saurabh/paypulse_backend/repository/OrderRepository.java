package com.saurabh.paypulse_backend.repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import com.saurabh.paypulse_backend.entity.Order;
import com.saurabh.paypulse_backend.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository
        extends JpaRepository<Order, UUID> {

    Optional<Order> findByMerchant_IdAndMerchantOrderId(
            UUID merchantId,
            String merchantOrderId);

    Optional<Order> findByIdAndMerchant_Id(
            UUID orderId,
            UUID merchantId);

    boolean existsByMerchant_IdAndMerchantOrderId(
            UUID merchantId,
            String merchantOrderId);

    Page<Order> findByMerchant_IdOrderByCreatedAtDesc(
            UUID merchantId,
            Pageable pageable);

    Optional<Order> findByCheckoutTokenDigest(
            String checkoutTokenDigest);

    Page<Order> findByStatusAndExpiresAtBefore(
            OrderStatus status,
            Instant expiresAt,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from PayOrder a where a.checkoutTokenDigest = ?1")
    Optional<Order> lock(String value);
}
