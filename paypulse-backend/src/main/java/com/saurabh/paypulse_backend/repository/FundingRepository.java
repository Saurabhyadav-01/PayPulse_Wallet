package com.saurabh.paypulse_backend.repository;

import com.saurabh.paypulse_backend.entity.Funding;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface FundingRepository extends JpaRepository<Funding, UUID>{

    Page<Funding> findByWallet_IdOrderByCrestedAtDesc( UUID wallet_id, Pageable pageable);
//    ham jo size pass karte h, uske according dynamically pagination hoti hai.
//    and phir ham uske according page number request karte hai.
}