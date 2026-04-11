package com.atelie.ecommerce.domain.creator.repository;

import com.atelie.ecommerce.domain.creator.model.CreatorSupportMessage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CreatorSupportMessageRepository {
    Optional<CreatorSupportMessage> findById(UUID id);
    List<CreatorSupportMessage> findByCreatorId(UUID creatorId);
    List<CreatorSupportMessage> findByCreatorIdOrderByCreatedAtDesc(UUID creatorId);
    CreatorSupportMessage save(CreatorSupportMessage message);
}
