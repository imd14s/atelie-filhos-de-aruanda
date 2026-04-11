package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaAffiliateRepository extends JpaRepository<AffiliateEntity, UUID> {

    Optional<AffiliateEntity> findByUserId(UUID userId);

    Optional<AffiliateEntity> findByCode(String code);

    boolean existsByUserId(UUID userId);

    boolean existsByCode(String code);

    org.springframework.data.domain.Page<AffiliateEntity> findByStatus(String status, org.springframework.data.domain.Pageable pageable);
}
