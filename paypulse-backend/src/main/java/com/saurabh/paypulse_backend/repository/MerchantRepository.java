package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.Merchant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface MerchantRepository extends JpaRepository<Merchant, UUID> {

//    Yahan _ nested property traversal indicate karta hai: Merchant → Account → id.
    Optional<Merchant> findByAccount_Id(UUID uuid);

    boolean existsByAccount_Id (UUID uuid);

}
