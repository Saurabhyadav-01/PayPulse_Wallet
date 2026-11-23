package com.saurabh.paypulse_backend.security;

import com.saurabh.paypulse_backend.entity.Account;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import java.security.SecureRandom;
import java.util.*;
import static org.assertj.core.api.Assertions.*;

class JwtServiceTest {
    private static String key() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }
    private final String secret = key();
    private final JwtService jwt = new JwtService(secret, "paypulse", "paypulse-api", 900);
    private final UUID family = UUID.randomUUID();
    private final Account account = new Account();

    private String issue() {
        account.setId(UUID.randomUUID());
        return jwt.generateAccessToken(account, family);
    }

    @Test
    void bindsIdentityToTheRefreshFamily() {
        var token = issue();
        assertThat(jwt.parseAccessToken(token)).isEqualTo(new JwtService.Identity(account.getId(), family));
    }

    @Test
    void rejectsAnotherIssuer() {
        var token = issue();
        var other = new JwtService(secret, "different", "paypulse-api", 900);
        assertThatThrownBy(() -> other.parseAccessToken(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsAnotherAudience() {
        var token = issue();
        var other = new JwtService(secret, "paypulse", "other-api", 900);
        assertThatThrownBy(() -> other.parseAccessToken(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void rejectsUnrelatedSigningKey() {
        var token = issue();
        var other = new JwtService(key(), "paypulse", "paypulse-api", 900);
        assertThatThrownBy(() -> other.parseAccessToken(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void invalidSettingsFailAtStartup() {
        assertThatThrownBy(() -> new JwtService("AA==", "paypulse", "api", 900)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new JwtService(secret, "paypulse", "api", 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Secrets(secret, secret)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void protectedReceiptsAreBoundToTheirContext() {
        var secrets = new Secrets(key(), secret);
        var sealed = secrets.seal("receipt", "alice");
        assertThat(secrets.open(sealed, "alice")).isEqualTo("receipt");
        assertThatThrownBy(() -> secrets.open(sealed, "bob")).isInstanceOf(IllegalStateException.class);
    }
}
