package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.WebhookDestination;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WebhookDestinationRepository extends JpaRepository<WebhookDestination, UUID> {

    List<WebhookDestination> findAllByMerchantId(UUID uuid);

    List<WebhookDestination> findByMerchantIdAndActiveTrue (UUID uuid);


}
