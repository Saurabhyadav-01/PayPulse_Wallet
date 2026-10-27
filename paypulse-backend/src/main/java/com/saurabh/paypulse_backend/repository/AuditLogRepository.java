package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.AuditLog;
import com.saurabh.paypulse_backend.enums.PrincipalType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AuditLogRepository
        extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findByActorAccount_IdOrderByCreatedAtDesc(
            UUID accountId,
            Pageable pageable);

    List<AuditLog> findAllByTraceIdOrderByCreatedAtAsc(
            String traceId);

    Page<AuditLog> findByActorTypeAndActorIdOrderByCreatedAtDesc(
            PrincipalType actorType,
            UUID actorId,
            Pageable pageable);

    Page<AuditLog> findByResourceTypeAndResourceIdOrderByCreatedAtDesc(
            String resourceType,
            UUID resourceId,
            Pageable pageable);
}