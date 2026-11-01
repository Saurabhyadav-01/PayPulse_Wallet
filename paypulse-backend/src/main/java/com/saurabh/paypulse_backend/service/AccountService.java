package com.saurabh.paypulse_backend.service;

import static com.saurabh.paypulse_backend.exception.Errors.*;

import com.saurabh.paypulse_backend.dto.request.RegisterRequest;
import com.saurabh.paypulse_backend.dto.response.AccountResponse;
import com.saurabh.paypulse_backend.entity.Account;
import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.enums.RoleName;
import com.saurabh.paypulse_backend.repository.AccountRepository;
import com.saurabh.paypulse_backend.repository.RoleRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class AccountService {
    private final AccountRepository accounts;
    private final RoleRepository roles;
    private final LedgerService ledger;
    private final PasswordEncoder encoder;
    private final AuditService audit;

    public static String handle(String value) {
        String text = value.strip().toLowerCase(Locale.ROOT);
        if (text.endsWith("@paypulse")) text = text.substring(0, text.length() - 9);
        if (text.length() < 3 || text.length() > 24 || !text.matches("[a-z0-9]+([.][a-z0-9]+)*")) {
            throw invalid("Invalid PayPulse ID");
        }
        return text + "@paypulse";
    }

    public AccountResponse register(RegisterRequest request) {
        String email = request.getEmail().strip().toLowerCase(Locale.ROOT);
        String id = handle(request.getHandle());
        if (accounts.existsByEmail(email) || accounts.existsByHandle(id)) {
            throw conflict("Email or PayPulse ID already registered");
        }
        if (request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw invalid("Password exceeds 72 UTF-8 bytes");
        }
        return AccountResponse.from(
                create(
                        email,
                        id,
                        request.getDisplayName().strip(),
                        encoder.encode(request.getPassword())));
    }

    public Account createFromProvider(String email) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        return create(
                email, "user" + suffix + "@paypulse", "Customer " + suffix.substring(0, 6), encoder.encode(UUID.randomUUID().toString()));
    }

    private Account create(String email, String handle, String displayName, String hash) {
        Account a = new Account();
        a.setDisplayName(displayName);
        a.setHandle(handle);
        a.setEmail(email);
        a.setEmailVerified(hash == null);
        a.setPasswordHash(hash);
        a.setStatus(AccountStatus.ACTIVE);
        a.getRoleNames().add(roles.findByName(RoleName.CUSTOMER).orElseThrow());
        accounts.saveAndFlush(a);
        ledger.open(a);
        audit.log(a, "REGISTER", "ACCOUNT", a.getId());
        return a;
    }

    public AccountResponse me(UUID id) {
        return AccountResponse.from(accounts.findById(id).orElseThrow(() -> missing()));
    }

    public AccountResponse rename(UUID id, String name) {
        var a = accounts.lock(id).orElseThrow(() -> missing());
        a.setDisplayName(name.strip());
        audit.log(a, "UPDATE_PROFILE", "ACCOUNT", id);
        return AccountResponse.from(a);
    }
}
