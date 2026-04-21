package com.atelie.ecommerce.domain.affiliate.repository;

import com.atelie.ecommerce.domain.affiliate.model.Affiliate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AffiliateRepository {
    Optional<Affiliate> findById(UUID affiliateId);
    Optional<Affiliate> findByUserId(UUID userId);
    Optional<Affiliate> findByCode(String code);
    Affiliate save(Affiliate affiliate);
    boolean existsByUserId(UUID userId);
    boolean existsByCode(String code);
    List<Affiliate> findAll();
    List<Affiliate> findByStatus(String status);
    org.springframework.data.domain.Page<Affiliate> findAll(String status, org.springframework.data.domain.Pageable pageable);
}
