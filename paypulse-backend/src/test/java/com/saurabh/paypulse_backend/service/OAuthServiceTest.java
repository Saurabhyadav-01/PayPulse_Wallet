package com.saurabh.paypulse_backend.service;

import com.saurabh.paypulse_backend.entity.Account;
import com.saurabh.paypulse_backend.enums.AuthProvider;
import com.saurabh.paypulse_backend.repository.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class OAuthServiceTest {
    private final AuthIdentityRepository identities = mock(AuthIdentityRepository.class);
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final AuthService auth = mock(AuthService.class);
    private final OAuthService service = new OAuthService(identities, accounts,
            mock(AccountService.class), auth, mock(AuditService.class));
    private final Account account = new Account();

    private String proof() {
        account.setId(UUID.randomUUID());
        when(accounts.findByEmail("local@example.org")).thenReturn(Optional.of(account));
        var response = (Map<?, ?>) service.signIn(AuthProvider.GOOGLE, "subject", "Local@example.org");
        assertThat(response.get("linkRequired")).isEqualTo(true);
        verifyNoInteractions(auth);
        return (String) response.get("proof");
    }

    @Test
    void existingEmailRequiresOwnerAndProofIsSingleUse() {
        String raw = proof();
        when(accounts.lock(account.getId())).thenReturn(Optional.of(account));
        service.link(account.getId(), raw);
        assertThatThrownBy(() -> service.link(account.getId(), raw)).isInstanceOf(ResponseStatusException.class);
        verify(identities).save(argThat(row -> row.getAccount() == account && row.getProvider() == AuthProvider.GOOGLE));
    }

    @Test
    void wrongOwnerCannotAttachIdentity() {
        String raw = proof();
        assertThatThrownBy(() -> service.link(UUID.randomUUID(), raw))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode().value()).isEqualTo(403));
        verify(identities, never()).save(any());
    }

    @Test
    void missingVerifiedEmailStopsSignIn() {
        assertThatThrownBy(() -> service.signIn(AuthProvider.GITHUB, "id", null))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode().value()).isEqualTo(401));
        verifyNoInteractions(auth, identities, accounts);
    }
}
