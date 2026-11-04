package com.saurabh.paypulse_backend.service;
import com.saurabh.paypulse_backend.security.*;

import static com.saurabh.paypulse_backend.exception.Errors.*;

import com.saurabh.paypulse_backend.dto.response.Views.*;
import com.saurabh.paypulse_backend.entity.Merchant;
import com.saurabh.paypulse_backend.entity.MerchantKey;
import com.saurabh.paypulse_backend.entity.WebhookDestination;
import com.saurabh.paypulse_backend.enums.MerchantKeyScope;
import com.saurabh.paypulse_backend.enums.MerchantStatus;
import com.saurabh.paypulse_backend.enums.RoleName;
import com.saurabh.paypulse_backend.repository.AccountRepository;
import com.saurabh.paypulse_backend.repository.MerchantKeyRepository;
import com.saurabh.paypulse_backend.repository.MerchantRepository;
import com.saurabh.paypulse_backend.repository.RoleRepository;
import com.saurabh.paypulse_backend.repository.WebhookDestinationRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional
public class MerchantService {
    private final AccountRepository accounts;
    private final MerchantRepository merchants;
    private final RoleRepository roles;
    private final MerchantKeyRepository keys;
    private final WebhookDestinationRepository destinations;
    private final AuditService audit;
    private final Secrets secrets;

    @Value("${paypulse.callback-url}")
    private String approvedUrl;

    @Value("${paypulse.callback-merchant}")
    private String approvedMerchant;

    public MerchantView onboard(UUID user, String name) {
        var a = accounts.lock(user).orElseThrow(() -> missing());
        if (merchants.findByAccount_Id(user).isPresent()) throw conflict("Already a merchant");
        a.getRoleNames().add(roles.findByName(RoleName.MERCHANT).orElseThrow());
        var m = new Merchant();
        m.setAccount(a);
        m.setBusinessName(name.strip());
        m.setStatus(MerchantStatus.ACTIVE);
        merchants.save(m);
        audit.log(a, "ONBOARD", "MERCHANT", m.getId());
        return new MerchantView(m.getId(), m.getBusinessName(), m.getStatus());
    }

    public Merchant own(UUID user) {
        return merchants
                .findByAccount_Id(user)
                .filter(m -> m.getStatus() == MerchantStatus.ACTIVE)
                .orElseThrow(() -> forbidden());
    }

    public UUID id(UUID user) {
        return own(user).getId();
    }

    public Map<String, Object> newKey(UUID user, MerchantKeyScope scope) {
        var m = own(user);
        String raw = "ppk_" + Secrets.random();
        var k = new MerchantKey();
        k.setMerchant(m);
        k.setKeyHash(Secrets.hash(raw));
        k.setKeyPrefix(raw.substring(0, 12));
        k.setScope(scope);
        k.setActive(true);
        k.setExpiresAt(Instant.now().plus(Duration.ofDays(90)));
        keys.save(k);
        audit.log(m.getAccount(), "ISSUE_KEY", "KEY", k.getId());
        return Map.of("id", k.getId(), "key", raw, "scope", scope, "expiresAt", k.getExpiresAt());
    }

    public List<Map<String, Object>> listKeys(UUID user) {
        return keys.findByMerchant_Id(id(user)).stream()
                .map(
                        k ->
                                Map.<String, Object>of(
                                        "id",
                                        k.getId(),
                                        "prefix",
                                        k.getKeyPrefix(),
                                        "scope",
                                        k.getScope(),
                                        "expiresAt",
                                        k.getExpiresAt(),
                                        "active",
                                        k.isActive() && k.getExpiresAt().isAfter(Instant.now())))
                .toList();
    }

    public void revoke(UUID user, UUID key) {
        var m = own(user);
        var k =
                keys.findById(key)
                        .filter(x -> x.getMerchant().getId().equals(m.getId()))
                        .orElseThrow(() -> missing());
        k.setActive(false);
        k.setRevokedAt(Instant.now());
        audit.log(m.getAccount(), "REVOKE_KEY", "KEY", key);
    }

    public boolean approved(UUID merchant, String url) {
        if (!merchant.toString().equals(approvedMerchant) || !url.equals(approvedUrl)) return false;
        try {
            URI uri = URI.create(url);
            return "https".equals(uri.getScheme())
                    && uri.getHost() != null
                    && uri.getUserInfo() == null
                    && uri.getFragment() == null
                    && (uri.getPort() == -1 || uri.getPort() == 443);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public Map<String, Object> configure(UUID user, String url) {
        accounts.lock(user).orElseThrow(() -> missing());
        var merchant = own(user);
        if (!approved(merchant.getId(), url)) throw rejected("Destination needs operator approval");
        destinations
                .findByMerchant_IdAndActiveTrue(merchant.getId())
                .ifPresent(d -> d.setActive(false));
        String secret = Secrets.random();
        var dest = new WebhookDestination();
        dest.setUrl(url);
        dest.setActive(true);
        dest.setMerchant(merchant);
        dest.setSecretEncrypted(secrets.seal(secret, "callback:" + merchant.getId()));
        destinations.save(dest);
        audit.log(merchant.getAccount(), "SET_WEBHOOK", "DESTINATION", dest.getId());
        return Map.of("id", dest.getId(), "signingSecret", secret);
    }
}
