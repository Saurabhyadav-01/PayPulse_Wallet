package com.saurabh.paypulse_backend.service;
import com.saurabh.paypulse_backend.security.*;

import static com.saurabh.paypulse_backend.exception.Errors.*;

import com.saurabh.paypulse_backend.entity.Account;
import com.saurabh.paypulse_backend.entity.AuthIdentity;
import com.saurabh.paypulse_backend.enums.AuthProvider;
import com.saurabh.paypulse_backend.repository.AccountRepository;
import com.saurabh.paypulse_backend.repository.AuthIdentityRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Transactional
public class OAuthService {
    private final AuthIdentityRepository identities;
    private final AccountRepository accounts;
    private final AccountService registration;
    private final AuthService auth;
    private final AuditService audit;
    private final Map<String, Proof> proofs = new ConcurrentHashMap<>();

    private record Proof(UUID owner, AuthProvider provider, String subject, Instant until) {}

    public Object signIn(AuthProvider provider, String subject, String verifiedEmail) {
        if (subject == null
                || subject.isBlank()
                || verifiedEmail == null
                || verifiedEmail.isBlank()
                || verifiedEmail.length() > 254) throw unauthorized();
        var linked = identities.findByProviderAndProviderUserId(provider, subject);
        if (linked.isPresent()) return auth.start(linked.get().getAccount());
        String email = verifiedEmail.strip().toLowerCase(Locale.ROOT);
        var local = accounts.findByEmail(email);
        if (local.isPresent()) {
            // Email equality alone is insufficient. Require the existing account's JWT as well.
            proofs.values().removeIf(p -> !p.until().isAfter(Instant.now()));
            if (proofs.size() >= 2000) throw conflict("Too many outstanding links");
            String raw = Secrets.random();
            proofs.put(
                    Secrets.hash(raw),
                    new Proof(
                            local.get().getId(),
                            provider,
                            subject,
                            Instant.now().plusSeconds(120)));
            return Map.of("linkRequired", true, "proof", raw, "expiresIn", 120);
        }
        Account a = registration.createFromProvider(email);
        connect(a, provider, subject);
        return auth.start(a);
    }

    public void link(UUID owner, String raw) {
        Proof p = proofs.remove(Secrets.hash(raw));
        if (p == null || !p.owner().equals(owner) || !p.until().isAfter(Instant.now()))
            throw forbidden();
        var account = accounts.lock(owner).orElseThrow(() -> missing());
        connect(account, p.provider(), p.subject());
    }

    private void connect(Account account, AuthProvider provider, String subject) {
        AuthIdentity id = new AuthIdentity();
        id.setAccount(account);
        id.setProvider(provider);
        id.setProviderUserId(subject);
        identities.save(id);
        account.setEmailVerified(true);
        audit.log(account, "LINK_" + provider, "AUTH_IDENTITY", id.getId());
    }
}
