package com.saurabh.paypulse_backend.security;

import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.repository.AccountRepository;
import com.saurabh.paypulse_backend.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SessionLookup {
    private final AccountRepository accounts;
    private final RefreshTokenRepository tokens;

    // Read current roles inside a transaction. Logout and suspension take effect on the next request.
    @Transactional(readOnly = true)
    public List<SimpleGrantedAuthority> currentAuthorities(JwtService.Identity identity) {
        var account = accounts.findById(identity.accountId())
                .filter(a -> a.getStatus() == AccountStatus.ACTIVE)
                .orElseThrow(() -> new BadCredentialsException("Inactive account"));
        if (!tokens.existsByFamilyIdAndAccount_IdAndRevokedFalseAndExpiresAtAfter(
                identity.familyId(), identity.accountId(), Instant.now())) {
            throw new BadCredentialsException("Inactive login");
        }
        return AccountPrincipal.authorities(account);
    }
}
