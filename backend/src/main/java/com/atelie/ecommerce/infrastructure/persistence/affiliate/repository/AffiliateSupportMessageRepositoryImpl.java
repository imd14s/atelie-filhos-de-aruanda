package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import com.atelie.ecommerce.domain.affiliate.model.AffiliateSupportMessage;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateSupportMessageRepository;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateSupportMessageEntity;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.mapper.AffiliatePersistenceMapper;

@Component
@RequiredArgsConstructor
public class AffiliateSupportMessageRepositoryImpl implements AffiliateSupportMessageRepository {

    private final JpaAffiliateSupportMessageRepository jpaRepository;
    private final AffiliatePersistenceMapper mapper;

    @Override
    public Optional<AffiliateSupportMessage> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<AffiliateSupportMessage> findByAffiliateId(UUID affiliateId) {
        return jpaRepository.findByAffiliateId(affiliateId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<AffiliateSupportMessage> findByAffiliateIdOrderByCreatedAtDesc(UUID affiliateId) {
        return jpaRepository.findByAffiliateIdOrderByCreatedAtDesc(affiliateId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public AffiliateSupportMessage save(AffiliateSupportMessage message) {
        AffiliateSupportMessageEntity entity = mapper.toEntity(message);
        return mapper.toDomain(jpaRepository.save(entity));
    }
}
