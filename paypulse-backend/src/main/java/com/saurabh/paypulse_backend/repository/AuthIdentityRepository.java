package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.AuthIdentity;
import com.saurabh.paypulse_backend.enums.AuthProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuthIdentityRepository
        extends JpaRepository<AuthIdentity, UUID> {

    Optional<AuthIdentity> findByProviderAndProviderUserId(
            AuthProvider provider,
            String providerUserId);

    Optional<AuthIdentity> findByAccount_IdAndProvider(
            UUID accountId,
            AuthProvider provider);

    List<AuthIdentity> findAllByAccount_Id(UUID accountId);

    boolean existsByProviderAndProviderUserId(
            AuthProvider provider,
            String providerUserId);
}