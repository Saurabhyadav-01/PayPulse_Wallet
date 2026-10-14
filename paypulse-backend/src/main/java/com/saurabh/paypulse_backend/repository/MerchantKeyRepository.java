package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.MerchantKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MerchantKeyRepository extends JpaRepository<MerchantKey, UUID> {

    Optional<MerchantKey> findByKeyHash(String keyHash);


    List<MerchantKey> findAllByMerchantId(UUID uuid);
}
