package com.saurabh.paypulse_backend.service;
import com.saurabh.paypulse_backend.security.*;

import static com.saurabh.paypulse_backend.exception.Errors.*;
import static com.saurabh.paypulse_backend.service.IdempotencyService.Result;

import com.saurabh.paypulse_backend.dto.request.Requests.NewOrder;
import com.saurabh.paypulse_backend.dto.response.Views.*;
import com.saurabh.paypulse_backend.entity.Merchant;
import com.saurabh.paypulse_backend.entity.Order;
import com.saurabh.paypulse_backend.entity.PaymentAttempt;
import com.saurabh.paypulse_backend.entity.Refund;
import com.saurabh.paypulse_backend.enums.JournalReferenceType;
import com.saurabh.paypulse_backend.enums.MerchantStatus;
import com.saurabh.paypulse_backend.enums.OrderStatus;
import com.saurabh.paypulse_backend.enums.PrincipalType;
import com.saurabh.paypulse_backend.enums.RefundStatus;
import com.saurabh.paypulse_backend.enums.RefundType;
import com.saurabh.paypulse_backend.repository.MerchantRepository;
import com.saurabh.paypulse_backend.repository.OrderRepository;
import com.saurabh.paypulse_backend.repository.PaymentAttemptRepository;
import com.saurabh.paypulse_backend.repository.RefundRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class CheckoutService {
    private final MerchantRepository merchants;
    private final OrderRepository orders;
    private final PaymentAttemptRepository payments;
    private final RefundRepository refunds;
    private final LedgerService ledger;
    private final OutboxService outbox;
    private final AuditService audit;

    public OrderView create(UUID merchantId, NewOrder body) {
        var merchant = merchants.findById(merchantId).orElseThrow(() -> missing());
        String token = Secrets.random();
        Order o = new Order();
        o.setAmount(LedgerService.money(body.amount()));
        o.setCurrency("INR");
        o.setMerchant(merchant);
        o.setMerchantOrderId(body.merchantOrderId().strip());
        o.setDescription(body.description());
        o.setCheckoutTokenDigest(Secrets.hash(token));
        o.setStatus(OrderStatus.CREATED);
        o.setExpiresAt(Instant.now().plusSeconds(900));
        orders.save(o);
        merchantAudit(merchant, "CREATE_ORDER", "ORDER", o.getId());
        return view(o, token, null);
    }

    private void merchantAudit(Merchant m, String action, String type, UUID resource) {
        audit.record(
                m.getAccount(), PrincipalType.MERCHANT, m.getId(), action, type, resource, true);
    }

    private boolean expired(Order o) {
        return o.getStatus() == OrderStatus.CREATED && !o.getExpiresAt().isAfter(Instant.now());
    }

    private OrderView view(Order o, String token, UUID paymentId) {
        return new OrderView(
                o.getId(),
                o.getMerchantOrderId(),
                o.getAmount(),
                o.getCurrency(),
                expired(o) ? OrderStatus.EXPIRED : o.getStatus(),
                o.getExpiresAt(),
                paymentId,
                token);
    }

    public OrderView order(UUID merchant, UUID id) {
        var o = orders.findByIdAndMerchant_Id(id, merchant).orElseThrow(() -> missing());
        return view(o, null, payments.findByOrder_Id(id).map(PaymentAttempt::getId).orElse(null));
    }

    private void checkOrder(Order o) {
        if (expired(o))
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.GONE, "Checkout expired");
        if (o.getStatus() != OrderStatus.CREATED) throw conflict("Order already processed");
        if (o.getMerchant().getStatus() != MerchantStatus.ACTIVE) throw forbidden();
    }

    public Map<String, Object> checkout(String token) {
        var order =
                orders.findByCheckoutTokenDigest(Secrets.hash(token)).orElseThrow(() -> missing());
        checkOrder(order);
        return Map.of(
                "orderId",
                order.getId(),
                "merchant",
                order.getMerchant().getBusinessName(),
                "amount",
                order.getAmount(),
                "currency",
                order.getCurrency(),
                "expiresAt",
                order.getExpiresAt());
    }

    public PaymentView pay(UUID payer, String token) {
        var order = orders.lock(Secrets.hash(token)).orElseThrow(() -> missing());
        checkOrder(order);
        var pair = ledger.lockPair(payer, order.getMerchant().getAccount().getId());
        checkOrder(order);
        UUID ref = UUID.randomUUID();
        var j = ledger.move(pair, order.getAmount(), JournalReferenceType.PAYMENT, ref, null);
        var p = new PaymentAttempt();
        p.setOrder(order);
        p.setPayerWallet(pair.from());
        p.setTransactionId("PP-" + ref);
        p.setAmount(order.getAmount());
        p.setJournal(j);
        p.setStatus(com.saurabh.paypulse_backend.enums.PaymentStatus.SUCCESS);
        p.setCompletedAt(Instant.now());
        payments.save(p);
        order.setStatus(OrderStatus.PAID);
        var result = PaymentView.from(p);
        outbox.emit(order.getMerchant(), "payment.succeeded", "PAYMENT", p.getId(), result);
        audit.log(pair.from().getAccount(), "PAY", "PAYMENT", p.getId());
        return result;
    }

    public PaymentView payment(UUID merchant, UUID id) {
        return payments.findById(id)
                .filter(p -> owns(p, merchant))
                .map(PaymentView::from)
                .orElseThrow(() -> missing());
    }

    private boolean owns(PaymentAttempt p, UUID merchant) {
        return p.getOrder().getMerchant().getId().equals(merchant);
    }

    public Result refund(UUID merchant, UUID paymentId, RefundType mode) {
        var p =
                payments.lock(paymentId)
                        .filter(row -> owns(row, merchant))
                        .orElseThrow(() -> missing());
        if (p.getStatus() != com.saurabh.paypulse_backend.enums.PaymentStatus.SUCCESS || refunds.existsByPaymentAttempt_Id(paymentId)) {
            throw conflict("A full refund is already recorded or the payment is ineligible");
        }
        var r = new Refund();
        r.setPaymentAttempt(p);
        r.setTransactionId("PP-" + UUID.randomUUID());
        r.setAmount(p.getAmount());
        r.setRefundType(mode);
        r.setStatus(RefundStatus.PENDING);
        refunds.save(r);
        boolean complete = settle(r);
        var m = p.getOrder().getMerchant();
        if (!complete) outbox.emit(m, "refund.pending", "REFUND", r.getId(), RefundView.from(r));
        merchantAudit(m, "REQUEST_REFUND", "REFUND", r.getId());
        return new Result(complete ? 201 : 202, RefundView.from(r));
    }

    private boolean settle(Refund refund) {
        var p = refund.getPaymentAttempt();
        var merchant = p.getOrder().getMerchant();
        if (merchant.getStatus() != MerchantStatus.ACTIVE) throw forbidden();
        var pair =
                ledger.lockPair(
                        merchant.getAccount().getId(), p.getPayerWallet().getAccount().getId());
        if (pair.from().getBalance().compareTo(refund.getAmount()) < 0) {
            if (refund.getRefundType() == RefundType.MANUAL)
                throw rejected("Insufficient merchant funds");
            refund.setNextCheckAt(Instant.now().plusSeconds(30));
            return false;
        }
        var j =
                ledger.move(
                        pair,
                        refund.getAmount(),
                        JournalReferenceType.REFUND,
                        UUID.fromString(refund.getTransactionId().substring(3)),
                        p.getJournal());
        refund.setJournal(j);
        refund.setNextCheckAt(null);
        refund.setStatus(RefundStatus.SUCCESS);
        refund.setCompletedAt(Instant.now());
        outbox.emit(
                merchant, "refund.succeeded", "REFUND", refund.getId(), RefundView.from(refund));
        audit.log(null, "POST_REFUND", "REFUND", refund.getId());
        return true;
    }

    public void retry(UUID id) {
        refunds.lock(id)
                .filter(
                        r ->
                                r.getStatus() == RefundStatus.PENDING
                                        && !r.getNextCheckAt().isAfter(Instant.now()))
                .ifPresent(this::settle);
    }

    public RefundView getRefund(UUID merchant, UUID id) {
        return refunds.findById(id)
                .filter(r -> owns(r.getPaymentAttempt(), merchant))
                .map(RefundView::from)
                .orElseThrow(() -> missing());
    }

    public List<PaymentView> payments(UUID merchant, int page, int size) {
        return payments
                .findByOrder_Merchant_IdOrderByCreatedAtDescIdDesc(merchant, Pages.of(page, size))
                .stream()
                .map(PaymentView::from)
                .toList();
    }

    public List<RefundView> refunds(UUID merchant, int page, int size) {
        return refunds
                .findByPaymentAttempt_Order_Merchant_IdOrderByCreatedAtDescIdDesc(
                        merchant, Pages.of(page, size))
                .stream()
                .map(RefundView::from)
                .toList();
    }
}
