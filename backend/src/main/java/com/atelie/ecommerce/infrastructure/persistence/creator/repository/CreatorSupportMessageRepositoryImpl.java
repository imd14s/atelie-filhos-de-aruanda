package com.atelie.ecommerce.infrastructure.persistence.creator.repository;

import com.atelie.ecommerce.domain.creator.model.CreatorSupportMessage;
import com.atelie.ecommerce.domain.creator.repository.CreatorSupportMessageRepository;
import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorSupportMessageEntity;
import com.atelie.ecommerce.infrastructure.persistence.creator.mapper.CreatorPersistenceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CreatorSupportMessageRepositoryImpl implements CreatorSupportMessageRepository {

    private final JpaCreatorSupportMessageRepository jpaRepository;
    private final CreatorPersistenceMapper mapper;

    @Override
    public Optional<CreatorSupportMessage> findById(UUID id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<CreatorSupportMessage> findByCreatorId(UUID creatorId) {
        return jpaRepository.findByCreatorId(creatorId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<CreatorSupportMessage> findByCreatorIdOrderByCreatedAtDesc(UUID creatorId) {
        return jpaRepository.findByCreatorIdOrderByCreatedAtDesc(creatorId).stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public CreatorSupportMessage save(CreatorSupportMessage message) {
        CreatorSupportMessageEntity entity = mapper.toEntity(message);
        return mapper.toDomain(jpaRepository.save(entity));
    }
}
