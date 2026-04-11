package com.atelie.ecommerce.infrastructure.persistence.creator.repository;

import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorSupportMessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface JpaCreatorSupportMessageRepository extends JpaRepository<CreatorSupportMessageEntity, UUID> {

    List<CreatorSupportMessageEntity> findByCreatorId(UUID creatorId);

    List<CreatorSupportMessageEntity> findByCreatorIdOrderByCreatedAtDesc(UUID creatorId);
}
