package com.saurabh.paypulse_backend.service;

import com.saurabh.paypulse_backend.dto.request.RegisterRequest;
import com.saurabh.paypulse_backend.dto.request.Requests.Login;
import com.saurabh.paypulse_backend.repository.*;
import com.saurabh.paypulse_backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountServiceTest {
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final LedgerService ledger = mock(LedgerService.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private final AuditService audit = mock(AuditService.class);
    private final AccountService service = new AccountService(accounts, mock(RoleRepository.class), ledger, encoder, audit);

    @Test
    void normalizesHandleOnlyOnce() {
        assertThat(AccountService.handle(" Test.User@PayPulse ")).isEqualTo("test.user@paypulse");
        assertThat(AccountService.handle("ABC")).isEqualTo("abc@paypulse");
    }

    @ParameterizedTest
    @ValueSource(strings = {"ab", ".name", "xyz.", "one..two", "a b", "a@other", "abcdefghijklmnopqrstuvwxyz"})
    void malformedHandlesReturnBadRequest(String bad) {
        assertThatThrownBy(() -> AccountService.handle(bad))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode().value()).isEqualTo(400));
    }

    private RegisterRequest request() {
        var r = new RegisterRequest();
        r.setEmail("A@example.org");
        r.setHandle("Alice");
        r.setPassword("example-password");
        r.setDisplayName("Alice");
        return r;
    }

    @Test
    void duplicateEmailDoesNotOpenWallet() {
        when(accounts.existsByEmail("a@example.org")).thenReturn(true);
        assertThatThrownBy(() -> service.register(request()))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode().value()).isEqualTo(409));
        verifyNoInteractions(ledger, encoder, audit);
    }

    @Test
    void enforcesPasswordLimitInBytes() {
        var r = request();
        r.setPassword("अ".repeat(25));
        assertThatThrownBy(() -> service.register(r))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode().value()).isEqualTo(400));
        verifyNoInteractions(ledger, encoder, audit);
    }

    @Test
    void failedAuthenticationCannotIssueTokens() {
        var manager = mock(AuthenticationManager.class);
        var tokens = mock(RefreshTokenRepository.class);
        var jwt = mock(JwtService.class);
        when(manager.authenticate(any())).thenThrow(new BadCredentialsException("Rejected"));
        var auth = new AuthService(accounts, tokens, manager, jwt, audit);
        assertThatThrownBy(() -> auth.login(new Login("alice@example.org", "wrong")))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> assertThat(e.getStatusCode().value()).isEqualTo(401));
        verifyNoInteractions(tokens, jwt, audit);
    }

    @ParameterizedTest
    @CsvSource({"-1,1", "0,0", "0,101", "1000001,5"})
    void rejectsPageOutsideBounds(int page, int size) {
        assertThatThrownBy(() -> Pages.of(page, size)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void pageIndexIsZeroBased() {
        assertThat(Pages.of(5, 27).getOffset()).isEqualTo(135);
    }
}
