package com.saurabh.paypulse_backend.service;

import com.saurabh.paypulse_backend.entity.Account;
import com.saurabh.paypulse_backend.entity.AuditLog;
import com.saurabh.paypulse_backend.enums.PrincipalType;
import com.saurabh.paypulse_backend.repository.AuditLogRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditService {
    private final AuditLogRepository audit;

    public void status(Account actor, UUID id, String status, String reason) {
        record(actor, PrincipalType.ACCOUNT, actor.getId(), "STATUS_" + status, "ACCOUNT", id, true)
                .setDetails(reason);
    }

    public void log(Account actor, String action, String type, UUID id) {
        record(
                actor,
                actor == null ? PrincipalType.SYSTEM : PrincipalType.ACCOUNT,
                actor == null ? null : actor.getId(),
                action,
                type,
                id,
                true);
    }

    public AuditLog record(
            Account account,
            PrincipalType actor,
            UUID actorId,
            String action,
            String type,
            UUID id,
            boolean success) {
        AuditLog row = new AuditLog();
        row.setActorAccount(account);
        row.setActorType(actor);
        row.setActorId(actorId);
        row.setAction(action);
        row.setResourceType(type);
        row.setResourceId(id);
        row.setSuccessful(success);
        row.setTraceId(UUID.randomUUID().toString());
        return audit.save(row);
    }
}
