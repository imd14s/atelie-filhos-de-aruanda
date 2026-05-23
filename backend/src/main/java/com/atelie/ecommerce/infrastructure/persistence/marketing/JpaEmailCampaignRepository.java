package com.atelie.ecommerce.infrastructure.persistence.marketing;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailCampaignEntity;

@Repository
public interface JpaEmailCampaignRepository extends JpaRepository<EmailCampaignEntity, UUID> {
    List<EmailCampaignEntity> findByStatus(EmailCampaign.CampaignStatus status);

    @Modifying
    @Query("UPDATE EmailCampaignEntity e SET e.signatureId = NULL WHERE e.signatureId = :signatureId")
    int clearSignatureId(UUID signatureId);
}
