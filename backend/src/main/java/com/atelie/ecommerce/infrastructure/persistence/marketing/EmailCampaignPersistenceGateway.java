package com.atelie.ecommerce.infrastructure.persistence.marketing;


import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import com.atelie.ecommerce.domain.marketing.gateway.EmailCampaignGateway;
import com.atelie.ecommerce.domain.marketing.model.EmailCampaign;
import com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailCampaignEntity;
import com.atelie.ecommerce.infrastructure.persistence.marketing.mapper.EmailCampaignPersistenceMapper;
import lombok.RequiredArgsConstructor;
@Component
@RequiredArgsConstructor
public class EmailCampaignPersistenceGateway implements EmailCampaignGateway {

    private final JpaEmailCampaignRepository repository;
    private final EmailCampaignPersistenceMapper mapper;

    @Override
    public List<EmailCampaign> findAll() {
        return repository.findAll().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public Page<EmailCampaign> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(mapper::toDomain);
    }

    @Override
    public Optional<EmailCampaign> findById(UUID campaignId) {
        return repository.findById(campaignId).map(mapper::toDomain);
    }

    @Override
    public EmailCampaign save(EmailCampaign emailCampaign) {
        EmailCampaignEntity entity = mapper.toEntity(emailCampaign);
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public void deleteById(UUID campaignId) {
        repository.deleteById(campaignId);
    }

    @Override
    public List<EmailCampaign> findByStatus(EmailCampaign.CampaignStatus status) {
        return repository.findByStatus(status)
                .stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsById(UUID campaignId) {
        return repository.existsById(campaignId);
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }
}
