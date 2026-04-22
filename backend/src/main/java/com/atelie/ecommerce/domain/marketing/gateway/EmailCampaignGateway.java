package com.atelie.ecommerce.domain.marketing.gateway;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;

public interface EmailCampaignGateway {
	List<EmailCampaign> findAll();

	Page<EmailCampaign> findAll(Pageable pageable);

Optional<EmailCampaign> findById(UUID identifier);

EmailCampaign saveEntity(EmailCampaign emailCampaign);

void deleteById(UUID identifier);

boolean existsById(UUID identifier);

	void deleteAll();

	List<EmailCampaign> findByStatus(EmailCampaign.CampaignStatus status);
}
