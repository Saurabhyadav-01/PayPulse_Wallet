package com.saurabh.paypulse_backend.service;

import com.saurabh.paypulse_backend.entity.*;
import com.saurabh.paypulse_backend.enums.*;
import com.saurabh.paypulse_backend.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LedgerServiceTest {
    @Mock WalletRepository wallets;
    @Mock JournalRepository journals;
    @Mock EntryRepository entries;
    @Mock LedgerAccountRepository accounts;
    @Mock FundingRepository funding;
    @InjectMocks LedgerService ledger;

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "9", "123.4", "99999999999999999.99"})
    void validMoneyHasTwoDecimals(String raw) {
        var value = LedgerService.money(new BigDecimal(raw));
        assertThat(value).isEqualByComparingTo(raw);
        assertThat(value.scale()).isEqualTo(2);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-1", "0.001", "100000000000000000", "1E+18"})
    void invalidAmountIsRejectedBeforePosting(BigDecimal amount) {
        assertThatThrownBy(() -> LedgerService.money(amount))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode().value()).isEqualTo(422));
    }

    private Wallet wallet(String balance) {
        var account = new Account();
        account.setStatus(AccountStatus.ACTIVE);
        var w = new Wallet();
        w.setAccount(account);
        w.setId(UUID.randomUUID());
        w.setBalance(new BigDecimal(balance));
        w.setCurrency("INR");
        w.setStatus(WalletStatus.ACTIVE);
        return w;
    }

    @Test
    void locksInUuidOrderButPreservesTransferDirection() {
        var first = new UUID(0, 1);
        var second = new UUID(0, 2);
        var from = wallet("20");
        var to = wallet("10");
        when(wallets.lock(first)).thenReturn(Optional.of(to));
        when(wallets.lock(second)).thenReturn(Optional.of(from));
        assertThat(ledger.lockPair(second, first)).isEqualTo(new LedgerService.Pair(from, to));
        var order = inOrder(wallets);
        order.verify(wallets).lock(first);
        order.verify(wallets).lock(second);
    }

    @Test
    void selfTransferNeverAcquiresLocks() {
        var id = UUID.randomUUID();
        assertThatThrownBy(() -> ledger.lockPair(id, id)).isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(wallets);
    }

    @Test
    void insufficientFundsDoNotMutateEitherWallet() {
        var pair = new LedgerService.Pair(wallet("4"), wallet("10"));
        assertThatThrownBy(() -> ledger.move(pair, new BigDecimal("4.01"), JournalReferenceType.TRANSFER,
                UUID.randomUUID(), null)).isInstanceOf(ResponseStatusException.class);
        assertThat(pair.from().getBalance()).isEqualByComparingTo("4");
        assertThat(pair.to().getBalance()).isEqualByComparingTo("10");
        verifyNoInteractions(journals, entries);
    }

    @Test
    void rechargeOverLimitNeverPosts() {
        var w = wallet("27");
        assertThatThrownBy(() -> ledger.fund(w, new BigDecimal("10000.01"), false))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(w.getBalance()).isEqualByComparingTo("27");
        verifyNoInteractions(journals, entries, funding);
    }

    private LedgerAccount link(Wallet w) {
        var a = new LedgerAccount();
        a.setId(UUID.randomUUID());
        a.setCurrency("INR");
        a.setActive(true);
        when(accounts.findByWallet_Id(w.getId())).thenReturn(Optional.of(a));
        return a;
    }

    @Test
    void transferPostsEqualDebitAndCreditUnderOneJournal() {
        var pair = new LedgerService.Pair(wallet("5.01"), wallet("7.00"));
        var debit = link(pair.from());
        var credit = link(pair.to());
        var amount = new BigDecimal("5.01");
        var j = ledger.move(pair, amount, JournalReferenceType.TRANSFER, UUID.randomUUID(), null);
        verify(journals).save(j);
        var lines = ArgumentCaptor.forClass(Entry.class);
        verify(entries, times(2)).save(lines.capture());
        assertThat(lines.getAllValues()).extracting(Entry::getJournal, Entry::getLedgerAccount,
                Entry::getLineNumber, Entry::getDirection, Entry::getAmount).containsExactly(
                tuple(j, debit, 1, EntryDirection.DEBIT, amount),
                tuple(j, credit, 2, EntryDirection.CREDIT, amount));
        assertThat(pair.from().getBalance()).isEqualByComparingTo("0.00");
        assertThat(pair.to().getBalance()).isEqualByComparingTo("12.01");
    }
}
