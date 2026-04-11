package com.atelie.ecommerce.infrastructure.persistence.creator.repository;

import com.atelie.ecommerce.domain.creator.model.Creator;
import com.atelie.ecommerce.domain.creator.repository.CreatorRepository;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.mapper.CreatorPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CreatorRepositoryImpl implements CreatorRepository {

    private final JpaCreatorRepository jpaRepository;
    private final CreatorPersistenceMapper mapper;

    @Override
    public Optional<Creator> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Creator> findByUserId(UUID userId) {
        return jpaRepository.findByUserId(userId).map(mapper::toDomain);
    }

    @Override
    public Optional<Creator> findByCode(String code) {
        return jpaRepository.findByCode(code).map(mapper::toDomain);
    }

    @Override
    public Creator save(Creator creator) {
        CreatorEntity entity = mapper.toEntity(creator);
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
    public List<Creator> findAll() {
        return jpaRepository.findAll().stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Creator> findByStatus(String status) {
        return jpaRepository.findAll().stream()
                .filter(entity -> entity.getStatus() != null && entity.getStatus().equals(status))
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public org.springframework.data.domain.Page<Creator> findAll(String status, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<CreatorEntity> entities;
        if (status != null && !status.isBlank()) {
            entities = jpaRepository.findByStatus(status, pageable);
        } else {
            entities = jpaRepository.findAll(pageable);
        }
        return entities.map(mapper::toDomain);
    }
}
