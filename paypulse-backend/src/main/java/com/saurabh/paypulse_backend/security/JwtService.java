package com.saurabh.paypulse_backend.security;

import com.saurabh.paypulse_backend.entity.Account;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey key;
    private final JwtParser parser;
    private final String issuer;
    private final String audience;
    @Getter
    private final long accessTtlSeconds;

    public JwtService(
            @Value("${paypulse.jwt-secret}") String secret,
            @Value("${paypulse.issuer}") String issuer,
            @Value("${paypulse.audience}") String audience,
            @Value("${paypulse.access-ttl-seconds}") long accessTtlSeconds) {

        byte[] bytes = Base64.getDecoder().decode(secret);

        if (bytes.length != 32) {
            throw new IllegalArgumentException(
                    "JWT secret must contain exactly 32 bytes");
        }

        if (accessTtlSeconds < 1 || issuer.isBlank() || audience.isBlank()) {
            throw new IllegalArgumentException("Invalid JWT configuration");
        }

        this.key = Keys.hmacShaKeyFor(bytes);
        this.issuer = issuer;
        this.audience = audience;
        this.accessTtlSeconds = accessTtlSeconds;

        this.parser = Jwts.parser()
                .verifyWith(key)
                .requireIssuer(issuer)
                .requireAudience(audience)
                .require("typ", "access")
                .build();
    }

    public String generateAccessToken(Account account, UUID family) {

        Instant now = Instant.now();

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .issuer(issuer)
                .audience().add(audience).and()
                .subject(account.getId().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(accessTtlSeconds)))
                .claim("typ", "access")
                .claim("sid", family.toString())
                .claim("roles", account.getRoleNames().stream()
                        .map(role -> role.getName().name())
                        .sorted()
                        .toList())
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }

    public record Identity(UUID accountId, UUID familyId) {}

    public Identity parseAccessToken(String raw) {

        Jws<Claims> parsed = parser.parseSignedClaims(raw);

        if (!"HS256".equals(parsed.getHeader().getAlgorithm())) {
            throw new JwtException("Invalid signing algorithm");
        }

        Claims claims = parsed.getPayload();

        String subject = claims.getSubject();
        String family = claims.get("sid", String.class);

        if (subject == null || family == null
                || claims.getExpiration() == null
                || !claims.getExpiration().toInstant().isAfter(Instant.now())) {

            throw new JwtException("Invalid access token");
        }

        return new Identity(
                UUID.fromString(subject),
                UUID.fromString(family)
        );
    }
}