package com.saurabh.paypulse_backend.service;

import static com.saurabh.paypulse_backend.exception.Errors.*;

import com.saurabh.paypulse_backend.dto.request.Requests.TransferRequest;
import com.saurabh.paypulse_backend.dto.response.Views.*;
import com.saurabh.paypulse_backend.entity.Transfer;
import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.enums.JournalReferenceType;
import com.saurabh.paypulse_backend.repository.AccountRepository;
import com.saurabh.paypulse_backend.repository.EntryRepository;
import com.saurabh.paypulse_backend.repository.LedgerAccountRepository;
import com.saurabh.paypulse_backend.repository.TransferRepository;
import com.saurabh.paypulse_backend.repository.WalletRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalletService {
    private final WalletRepository wallets;
    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final EntryRepository entries;
    private final LedgerAccountRepository ledgerAccounts;
    private final LedgerService ledger;
    private final AuditService audit;

    public Balance balance(UUID owner) {
        var w = wallets.findByAccount_Id(owner).orElseThrow(() -> missing());
        return new Balance(w.getId(), w.getBalance(), w.getCurrency(), w.getStatus());
    }

    public Recipient recipient(String handle) {
        var a =
                accounts.findByHandle(AccountService.handle(handle))
                        .filter(account -> account.getStatus() == AccountStatus.ACTIVE)
                        .orElseThrow(() -> missing());
        return new Recipient(a.getDisplayName(), a.getHandle());
    }

    @Transactional
    public Movement recharge(UUID owner, BigDecimal amount) {
        var wallet = wallets.lock(owner).orElseThrow(() -> missing());
        var j = ledger.fund(wallet, amount, false);
        audit.log(wallet.getAccount(), "RECHARGE", "JOURNAL", j.getId());
        return detail(owner, j.getId());
    }

    @Transactional
    public Movement transfer(UUID owner, TransferRequest request) {
        var receiver =
                accounts.findByHandle(AccountService.handle(request.payPulseId()))
                        .orElseThrow(() -> missing());
        var pair = ledger.lockPair(owner, receiver.getId());
        UUID ref = UUID.randomUUID();
        var j = ledger.move(pair, request.amount(), JournalReferenceType.TRANSFER, ref, null);
        var t = new Transfer();
        t.setSenderWallet(pair.from());
        t.setReceiverWallet(pair.to());
        t.setAmount(request.amount());
        t.setJournal(j);
        t.setTransactionId("PP-" + ref);
        t.setStatus(com.saurabh.paypulse_backend.enums.TransferStatus.SUCCESS);
        transfers.save(t);
        audit.log(pair.from().getAccount(), "TRANSFER", "TRANSFER", t.getId());
        return detail(owner, j.getId());
    }

    private UUID ledgerId(UUID owner) {
        return ledgerAccounts.findByWallet_Id(balance(owner).id()).orElseThrow().getId();
    }

    public List<Movement> history(UUID owner, int page, int size) {
        return entries
                .findByLedgerAccount_IdOrderByCreatedAtDescIdDesc(
                        ledgerId(owner), Pages.of(page, size))
                .stream()
                .map(Movement::from)
                .toList();
    }

    public Movement detail(UUID owner, UUID id) {
        return entries.findByLedgerAccount_IdAndJournal_Id(ledgerId(owner), id)
                .map(Movement::from)
                .orElseThrow(() -> missing());
    }
}
