package com.saurabh.paypulse_backend.repository;
import java.time.Instant;
import org.springframework.data.jpa.repository.Query;

import com.saurabh.paypulse_backend.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository
        extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findAllByFamilyIdAndRevokedFalse(
            UUID familyId);

    List<RefreshToken> findAllByAccount_IdAndRevokedFalse(
            UUID accountId);

    @Query("select t.account.id from RefreshToken t where t.tokenHash = ?1")
    Optional<UUID> owner(String hash);


    List<RefreshToken> findByFamilyId(UUID family);


    boolean existsByFamilyIdAndAccount_IdAndRevokedFalseAndExpiresAtAfter(
            UUID family, UUID account, Instant now);


    List<RefreshToken> findByAccount_IdAndRevokedFalse(UUID account);
}
