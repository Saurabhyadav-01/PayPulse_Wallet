package com.saurabh.paypulse_backend.repository;
import java.util.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import com.saurabh.paypulse_backend.entity.OutboxEvent;
import com.saurabh.paypulse_backend.enums.OutboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, UUID> {

    List<OutboxEvent>
    findByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
            OutboxStatus status,
            Instant nextAttemptAt,
            Pageable pageable);

    List<OutboxEvent> findByStatusAndLeaseUntilLessThanEqual(
            OutboxStatus status,
            Instant leaseUntil,
            Pageable pageable);

    List<OutboxEvent> findAllByAggregateTypeAndAggregateId(
            String aggregateType,
            UUID aggregateId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from OutboxEvent a where a.id = ?1")
    Optional<OutboxEvent> lock(UUID value);


    List<OutboxEvent> findByMerchant_IdOrderByCreatedAtDescIdDesc(UUID merchant, Pageable page);


    @Query(
            "select e.id from OutboxEvent e where (e.status = ?1 and e.nextAttemptAt <= ?3) or"
                + " (e.status = ?2 and e.leaseUntil <= ?3) order by e.nextAttemptAt")
    List<UUID> due(OutboxStatus ready, OutboxStatus stale, Instant now, Pageable page);
}
