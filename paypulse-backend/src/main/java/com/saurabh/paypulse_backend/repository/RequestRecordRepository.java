package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.RequestRecord;
import com.saurabh.paypulse_backend.enums.PrincipalType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RequestRecordRepository
        extends JpaRepository<RequestRecord, UUID> {

    Optional<RequestRecord>
    findByPrincipalTypeAndPrincipalIdAndOperationAndIdempotencyKey(
            PrincipalType principalType,
            UUID principalId,
            String operation,
            String idempotencyKey);
}