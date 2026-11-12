package com.saurabh.paypulse_backend.security;

import com.saurabh.paypulse_backend.entity.Account;
import com.saurabh.paypulse_backend.enums.AccountStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.List;
import java.util.UUID;

// Spring can erase the password here without touching the managed Account entity.
public final class AccountPrincipal extends User {
    private final UUID accountId;

    public AccountPrincipal(Account account) {
        super(account.getEmail(), account.getPasswordHash(),
                account.getStatus() == AccountStatus.ACTIVE,
                true, true, true, authorities(account));
        this.accountId = account.getId();
    }

    public UUID getAccountId() {
        return accountId;
    }

    public static List<SimpleGrantedAuthority> authorities(Account account) {
        return account.getRoleNames().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName().name()))
                .toList();
    }
}
