package com.atelie.ecommerce.domain.marketing.gateway;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmailCampaignGateway {
    List<EmailCampaign> findAll();
    Optional<EmailCampaign> findById(UUID id);
    EmailCampaign save(EmailCampaign emailCampaign);
    void deleteById(UUID id);
    boolean existsById(UUID id);
    void deleteAll();
    List<EmailCampaign> findByStatus(EmailCampaign.CampaignStatus status);
}
