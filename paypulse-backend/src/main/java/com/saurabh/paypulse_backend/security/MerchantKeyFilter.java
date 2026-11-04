package com.saurabh.paypulse_backend.security;

import com.saurabh.paypulse_backend.entity.MerchantKey;
import com.saurabh.paypulse_backend.enums.AccountStatus;
import com.saurabh.paypulse_backend.enums.MerchantKeyScope;
import com.saurabh.paypulse_backend.enums.MerchantStatus;
import com.saurabh.paypulse_backend.repository.MerchantKeyRepository;

import jakarta.servlet.*;
import jakarta.servlet.http.*;

import lombok.RequiredArgsConstructor;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

// Installed only in the merchant-server chain. Never a global servlet filter.
@RequiredArgsConstructor
public class MerchantKeyFilter extends OncePerRequestFilter {
    private final MerchantKeyRepository keys;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        String key = request.getHeader("X-Merchant-Key");
        MerchantKey row =
                key == null || key.length() > 100
                        ? null
                        : keys.findByKeyHash(Secrets.hash(key)).orElse(null);
        if (row == null
                || !row.isActive()
                || row.getRevokedAt() != null
                || !row.getExpiresAt().isAfter(Instant.now())
                || row.getMerchant().getStatus() != MerchantStatus.ACTIVE
                || row.getMerchant().getAccount().getStatus() != AccountStatus.ACTIVE) {
            response.setStatus(401);
            return;
        }
        if (!"GET".equals(request.getMethod()) && row.getScope() != MerchantKeyScope.FULL_ACCESS) {
            response.setStatus(403);
            return;
        }
        var ctx = SecurityContextHolder.createEmptyContext();
        ctx.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(
                        row.getMerchant().getId().toString(),
                        null,
                        List.of(new SimpleGrantedAuthority("MERCHANT_KEY"))));
        SecurityContextHolder.setContext(ctx);
        chain.doFilter(request, response);
    }
}
