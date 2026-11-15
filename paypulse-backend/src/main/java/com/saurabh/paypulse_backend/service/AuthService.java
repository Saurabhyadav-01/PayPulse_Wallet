package com.saurabh.paypulse_backend.service;
import com.saurabh.paypulse_backend.security.*;

import static com.saurabh.paypulse_backend.exception.Errors.*;

import com.saurabh.paypulse_backend.dto.request.Requests.Login;
import com.saurabh.paypulse_backend.dto.response.Views.Tokens;
import com.saurabh.paypulse_backend.entity.Account;
import com.saurabh.paypulse_backend.entity.RefreshToken;
import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.enums.PrincipalType;
import com.saurabh.paypulse_backend.repository.AccountRepository;
import com.saurabh.paypulse_backend.repository.RefreshTokenRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {
    private final AccountRepository accounts;
    private final RefreshTokenRepository tokens;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwt;
    private final AuditService audit;

    @Value("${paypulse.refresh-ttl-seconds}")
    private long refreshTtlSeconds;

    // Internal only. The browser receives tokens() as JSON and refreshToken() as an HttpOnly cookie.
    public record IssuedSession(Tokens tokens, String refreshToken, Instant expiresAt) {
        @Override public String toString() { return "IssuedSession[redacted]"; }
    }

    public IssuedSession login(Login body) {
        if (body.password().getBytes(StandardCharsets.UTF_8).length > 72) throw unauthorized();
        var credentials = UsernamePasswordAuthenticationToken.unauthenticated(
                body.email(), body.password());
        AccountPrincipal principal;
        try {
            var authenticated = authenticationManager.authenticate(credentials);
            principal = (AccountPrincipal) authenticated.getPrincipal();
        } catch (AuthenticationException ex) {
            throw unauthorized();
        }
        return start(accounts.findById(principal.getAccountId()).orElseThrow(() -> unauthorized()));
    }

    public IssuedSession start(Account account) {
        if (account.getStatus() != AccountStatus.ACTIVE) throw unauthorized();
        audit.log(account, "LOGIN", "ACCOUNT", account.getId());
        return issue(account, UUID.randomUUID(), Instant.now().plusSeconds(refreshTtlSeconds), null);
    }

    private IssuedSession issue(Account account, UUID family, Instant expiry, RefreshToken old) {
        String raw = Secrets.random();
        RefreshToken token = new RefreshToken();
        token.setTokenHash(Secrets.hash(raw));
        token.setAccount(account);
        token.setFamilyId(family);
        token.setExpiresAt(expiry);
        tokens.save(token);
        if (old != null) {
            old.setRevoked(true);
            old.setUsedAt(Instant.now());
            old.setRevokedAt(Instant.now());
            old.setReplacedBy(token);
        }
        var access = new Tokens(jwt.generateAccessToken(account, family), jwt.getAccessTtlSeconds(), "Bearer");
        return new IssuedSession(access, raw, expiry);
    }

    // Lock the owner before reading the current token state. Rotations and logout serialize per
    // account.
    private Optional<RefreshToken> locked(String raw) {
        String hash = Secrets.hash(raw);
        Optional<UUID> owner = tokens.owner(hash);
        if (owner.isEmpty()) return Optional.empty();
        accounts.lock(owner.get()).orElseThrow(() -> unauthorized());
        return tokens.findByTokenHash(hash);
    }

    // Return empty, then signal 401 in the controller AFTER the revocation transaction commits.
    public Optional<IssuedSession> rotate(String raw) {
        var token = locked(raw).orElse(null);
        if (token == null) return Optional.empty();
        Account a = token.getAccount();
        if (token.isRevoked()
                || !token.getExpiresAt().isAfter(Instant.now())
                || a.getStatus() != AccountStatus.ACTIVE) {
            revoke(token);
            audit.record(
                    a,
                    PrincipalType.ACCOUNT,
                    a.getId(),
                    "REFRESH_DENIED",
                    "FAMILY",
                    token.getFamilyId(),
                    false);
            return Optional.empty();
        }
        return Optional.of(issue(a, token.getFamilyId(), token.getExpiresAt(), token));
    }

    public void logout(String raw) {
        locked(raw)
                .ifPresent(
                        token -> {
                            revoke(token);
                            audit.log(token.getAccount(), "LOGOUT", "FAMILY", token.getFamilyId());
                        });
    }

    private void revoke(RefreshToken token) {
        for (RefreshToken member : tokens.findAllByFamilyIdAndRevokedFalse(token.getFamilyId())) {
            member.setRevoked(true);
            member.setRevokedAt(Instant.now());
        }
    }
}
