package com.atelie.ecommerce.infrastructure.persistence.affiliate.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import com.atelie.ecommerce.domain.affiliate.model.Affiliate;
import com.atelie.ecommerce.domain.affiliate.repository.AffiliateRepository;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.entity.AffiliateEntity;
import com.atelie.ecommerce.infrastructure.persistence.affiliate.mapper.AffiliatePersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AffiliateRepositoryImpl implements AffiliateRepository {

    private final JpaAffiliateRepository jpaRepository;
    private final AffiliatePersistenceMapper mapper;

    @Override
    public Optional<Affiliate> findById(UUID affiliateId) {
        return jpaRepository.findById(affiliateId).map(mapper::toDomain);
    }

    @Override
    public Optional<Affiliate> findByUserId(UUID userId) {
        return jpaRepository.findByUserId(userId).map(mapper::toDomain);
    }

    @Override
    public Optional<Affiliate> findByCode(String code) {
        return jpaRepository.findByCode(code).map(mapper::toDomain);
    }

    @Override
    public Affiliate save(Affiliate affiliate) {
        AffiliateEntity entity = mapper.toEntity(affiliate);
        return mapper.toDomain(jpaRepository.save(entity));
    }

    @Override
    public boolean existsByUserId(UUID userId) {
        return jpaRepository.existsByUserId(userId);
    }

    @Override
    public boolean existsByCode(String code) {
        return jpaRepository.existsByCode(code);
    }

    @Override
    public List<Affiliate> findAll() {
        return jpaRepository.findAll().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Affiliate> findByStatus(String status) {
        return jpaRepository.findAll().stream()
                .filter(entity -> entity.getStatus() != null && entity.getStatus().equals(status))
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public org.springframework.data.domain.Page<Affiliate> findAll(String status, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<AffiliateEntity> entities;
        if (status != null && !status.isBlank()) {
            entities = jpaRepository.findByStatus(status, pageable);
        } else {
            entities = jpaRepository.findAll(pageable);
        }
        return entities.map(mapper::toDomain);
    }
}
