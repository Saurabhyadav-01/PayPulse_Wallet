package com.saurabh.paypulse_backend.service;

import static com.saurabh.paypulse_backend.exception.Errors.*;

import com.saurabh.paypulse_backend.dto.response.Views.EventView;
import com.saurabh.paypulse_backend.entity.Merchant;
import com.saurabh.paypulse_backend.entity.OutboxEvent;
import com.saurabh.paypulse_backend.enums.OutboxStatus;
import com.saurabh.paypulse_backend.repository.DeliveryAttemptRepository;
import com.saurabh.paypulse_backend.repository.OutboxEventRepository;
import com.saurabh.paypulse_backend.repository.WebhookDestinationRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class OutboxService {
    private final WebhookDestinationRepository destinations;
    private final OutboxEventRepository events;
    private final DeliveryAttemptRepository attempts;
    private final ObjectMapper json;
    private final AuditService audit;

    public void emit(Merchant merchant, String eventType, String type, UUID resource, Object body) {
        var event = new OutboxEvent();
        event.setMerchant(merchant);
        event.setEventType(eventType);
        event.setAggregateType(type);
        event.setAggregateId(resource);
        
        event.setStatus(
                destinations.findByMerchant_IdAndActiveTrue(merchant.getId()).isEmpty() ? OutboxStatus.PROCESSED : OutboxStatus.PENDING);
        event.setNextAttemptAt(Instant.now());
        event.setPayload(json.writeValueAsString(Map.of("type", eventType, "data", body)));
        events.save(event);
    }

    public List<EventView> events(UUID merchant, int page, int size) {
        return events
                .findByMerchant_IdOrderByCreatedAtDescIdDesc(merchant, Pages.of(page, size))
                .stream()
                .map(EventView::from)
                .toList();
    }

    public List<Map<String, Object>> attempts(UUID merchant, UUID id) {
        events.findById(id)
                .filter(e -> e.getMerchant().getId().equals(merchant))
                .orElseThrow(() -> missing());
        return attempts.findByOutboxEvent_IdOrderByAttemptNumberDesc(id).stream()
                .map(
                        a ->
                                Map.<String, Object>of(
                                        "attempt",
                                        a.getAttemptNumber(),
                                        "status",
                                        a.getStatus(),
                                        "code",
                                        java.util.Objects.requireNonNullElse(a.getHttpStatus(),0),
                                        "time",
                                        a.getCreatedAt()))
                .toList();
    }

    public EventView replay(UUID merchant, UUID id) {
        var e =
                events.lock(id)
                        .filter(x -> x.getMerchant().getId().equals(merchant))
                        .orElseThrow(() -> missing());
        if (e.getStatus() != OutboxStatus.FAILED)
            throw conflict("Only exhausted events can be replayed");
        destinations.findByMerchant_IdAndActiveTrue(merchant).orElseThrow(() -> missing());
        e.setStatus(OutboxStatus.PENDING);
        e.setNextAttemptAt(Instant.now());
        audit.log(e.getMerchant().getAccount(), "REPLAY", "EVENT", id);
        return EventView.from(e);
    }
}
