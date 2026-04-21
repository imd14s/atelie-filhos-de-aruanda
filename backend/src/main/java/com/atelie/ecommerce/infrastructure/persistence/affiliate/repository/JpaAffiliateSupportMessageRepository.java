package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateSupportMessageEntity;

@Repository
public interface JpaAffiliateSupportMessageRepository extends JpaRepository<AffiliateSupportMessageEntity, UUID> {

    List<AffiliateSupportMessageEntity> findByAffiliateId(UUID affiliateId);

    List<AffiliateSupportMessageEntity> findByAffiliateIdOrderByCreatedAtDesc(UUID affiliateId);
}
