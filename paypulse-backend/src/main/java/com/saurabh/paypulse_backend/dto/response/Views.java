package com.saurabh.paypulse_backend.dto.response;

import com.saurabh.paypulse_backend.entity.Entry;
import com.saurabh.paypulse_backend.entity.Journal;
import com.saurabh.paypulse_backend.entity.OutboxEvent;
import com.saurabh.paypulse_backend.entity.PaymentAttempt;
import com.saurabh.paypulse_backend.entity.Refund;
import com.saurabh.paypulse_backend.enums.EntryDirection;
import com.saurabh.paypulse_backend.enums.JournalReferenceType;
import com.saurabh.paypulse_backend.enums.MerchantStatus;
import com.saurabh.paypulse_backend.enums.OrderStatus;
import com.saurabh.paypulse_backend.enums.OutboxStatus;
import com.saurabh.paypulse_backend.enums.RefundStatus;
import com.saurabh.paypulse_backend.enums.WalletStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class Views {
    private Views() {}

    public record Tokens(
            String accessToken, long expiresIn, String tokenType) {
        public String toString() {
            return "Tokens[redacted]";
        }
    }

    public record Balance(UUID id, BigDecimal balance, String currency, WalletStatus status) {}

    public record Recipient(String displayName, String handle) {}

    public record Movement(
            UUID id,
            String transactionId,
            JournalReferenceType type,
            EntryDirection direction,
            BigDecimal amount,
            Instant createdAt) {
        public static Movement from(Entry e) {
            Journal j = e.getJournal();
            return new Movement(
                    j.getId(),
                    "PP-" + j.getReferenceId(),
                    j.getReferenceType(),
                    e.getDirection(),
                    e.getAmount(),
                    j.getCreatedAt());
        }
    }

    public record MerchantView(UUID id, String businessName, MerchantStatus status) {}

    public record OrderView(
            UUID id,
            String merchantOrderId,
            BigDecimal amount,
            String currency,
            OrderStatus status,
            Instant expiresAt,
            UUID paymentId,
            String checkoutToken) {}

    public record PaymentView(
            UUID id,
            UUID orderId,
            BigDecimal amount,
            String transactionId,
            String status,
            Instant createdAt) {
        public static PaymentView from(PaymentAttempt p) {
            return new PaymentView(
                    p.getId(),
                    p.getOrder().getId(),
                    p.getAmount(),
                    p.getTransactionId(),
                    p.getStatus().name(),
                    p.getCreatedAt());
        }
    }

    public record RefundView(
            UUID id,
            UUID paymentId,
            BigDecimal amount,
            RefundStatus status,
            String transactionId,
            Instant createdAt) {
        public static RefundView from(Refund r) {
            return new RefundView(
                    r.getId(),
                    r.getPaymentAttempt().getId(),
                    r.getAmount(),
                    r.getStatus(),
                    r.getTransactionId(),
                    r.getCreatedAt());
        }
    }

    public record EventView(
            UUID id, String type, UUID resourceId, OutboxStatus status, int attempts) {
        public static EventView from(OutboxEvent e) {
            return new EventView(
                    e.getId(),
                    e.getEventType(),
                    e.getAggregateId(),
                    e.getStatus(),
                    e.getAttemptCount());
        }
    }
}
