package com.saurabh.paypulse_backend.service;

import static com.saurabh.paypulse_backend.exception.Errors.*;

import com.saurabh.paypulse_backend.entity.Account;
import com.saurabh.paypulse_backend.entity.Entry;
import com.saurabh.paypulse_backend.entity.Funding;
import com.saurabh.paypulse_backend.entity.Journal;
import com.saurabh.paypulse_backend.entity.LedgerAccount;
import com.saurabh.paypulse_backend.entity.Wallet;
import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.enums.EntryDirection;
import com.saurabh.paypulse_backend.enums.JournalReferenceType;
import com.saurabh.paypulse_backend.enums.LedgerAccountType;
import com.saurabh.paypulse_backend.enums.WalletStatus;
import com.saurabh.paypulse_backend.repository.EntryRepository;
import com.saurabh.paypulse_backend.repository.FundingRepository;
import com.saurabh.paypulse_backend.repository.JournalRepository;
import com.saurabh.paypulse_backend.repository.LedgerAccountRepository;
import com.saurabh.paypulse_backend.repository.WalletRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

import java.math.*;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class LedgerService {
    private final LedgerAccountRepository ledger;
    private final JournalRepository journals;
    private final EntryRepository entries;
    private final WalletRepository wallets;
    private final FundingRepository funding;

    public static BigDecimal money(BigDecimal amount) {
        if (amount == null
                || amount.signum() <= 0
                || amount.scale() > 2
                || amount.precision() - amount.scale() > 17) {
            throw rejected("Enter a positive INR amount with at most two decimal places");
        }
        return amount.setScale(2, RoundingMode.UNNECESSARY);
    }

    public void open(Account account) {
        Wallet w = new Wallet();
        w.setAccount(account);
        w.setCurrency("INR");
        w.setBalance(BigDecimal.ZERO);
        w.setStatus(WalletStatus.ACTIVE);
        wallets.save(w);

        LedgerAccount l = new LedgerAccount();
        l.setAccountCode("WALLET_" + w.getId());
        l.setName("Wallet " + account.getHandle());
        l.setCurrency("INR");
        l.setActive(true);
        l.setAccountType(LedgerAccountType.LIABILITY);
        l.setWallet(w);
        ledger.save(l);
        fund(w, new BigDecimal("10000.00"), true);
    }

    public Journal fund(Wallet wallet, BigDecimal amount, boolean opening) {
        BigDecimal value = money(amount);
        if (value.compareTo(new BigDecimal("10000.00")) > 0) throw rejected("Limit is INR 10000");
        credit(wallet, value);
        JournalReferenceType type =
                JournalReferenceType.FUNDING;
        UUID ref = UUID.randomUUID();
        Journal journal =
                post(
                        type,
                        ref,
                        value,
                        ledger.findByAccountCode(com.saurabh.paypulse_backend.enums.SystemLedgerAccountCode.BANK_CLEARING.name()).orElseThrow(),
                        ledger.findByWallet_Id(wallet.getId()).orElseThrow(),
                        null);
        Funding f = new Funding();
        f.setWallet(wallet);
        f.setTransactionId("PP-" + ref);
        f.setReferenceId(opening ? "OPENING_" + wallet.getId() : "RECHARGE_" + ref);
        f.setAmount(value);
        f.setJournal(journal);
        f.setStatus(com.saurabh.paypulse_backend.enums.FundingStatus.SUCCESS);
        funding.save(f);
        return journal;
    }

    // Use a single, stable lock order for transfers, purchases and refunds.
    public record Pair(Wallet from, Wallet to) {}

    public Pair lockPair(UUID sender, UUID receiver) {
        int order = sender.compareTo(receiver);
        if (order == 0) throw rejected("Both sides use the same wallet");
        Wallet first = wallets.lock(order < 0 ? sender : receiver).orElseThrow(() -> missing());
        Wallet second = wallets.lock(order < 0 ? receiver : sender).orElseThrow(() -> missing());
        check(first);
        check(second);
        return order < 0 ? new Pair(first, second) : new Pair(second, first);
    }

    private void check(Wallet w) {
        if (w.getStatus() != WalletStatus.ACTIVE
                || w.getAccount().getStatus() != AccountStatus.ACTIVE
                || !"INR".equals(w.getCurrency())) throw forbidden();
    }

    private void credit(Wallet w, BigDecimal value) {
        check(w);
        BigDecimal next = w.getBalance().add(value);
        if (next.precision() - next.scale() > 17) throw rejected("Balance limit reached");
        w.setBalance(next);
    }

    public Journal move(
            Pair pair, BigDecimal amount, JournalReferenceType type, UUID ref, Journal reversal) {
        BigDecimal value = money(amount);
        Wallet from = pair.from();
        if (from.getBalance().compareTo(value) < 0) throw rejected("Insufficient balance");
        from.setBalance(from.getBalance().subtract(value));
        credit(pair.to(), value);
        return post(
                type,
                ref,
                value,
                ledger.findByWallet_Id(from.getId()).orElseThrow(),
                ledger.findByWallet_Id(pair.to().getId()).orElseThrow(),
                reversal);
    }

    private Journal post(
            JournalReferenceType type,
            UUID ref,
            BigDecimal amount,
            LedgerAccount debit,
            LedgerAccount credit,
            Journal reversal) {
        if (debit.getId().equals(credit.getId())
                || !debit.isActive()
                || !credit.isActive()
                || !"INR".equals(debit.getCurrency())
                || !"INR".equals(credit.getCurrency())) {
            throw conflict("Ledger unavailable");
        }
        Journal j = new Journal();
        j.setReferenceType(type);
        j.setReferenceId(ref);
        j.setCurrency("INR");
        j.setReversalOf(reversal);
        journals.save(j);
        line(j, debit, 1, EntryDirection.DEBIT, amount);
        line(j, credit, 2, EntryDirection.CREDIT, amount);
        return j;
    }

    private void line(
            Journal j,
            LedgerAccount account,
            int number,
            EntryDirection direction,
            BigDecimal amount) {
        Entry e = new Entry();
        e.setJournal(j);
        e.setLedgerAccount(account);
        e.setLineNumber(number);
        e.setDirection(direction);
        e.setAmount(amount);
        entries.save(e);
    }
}
