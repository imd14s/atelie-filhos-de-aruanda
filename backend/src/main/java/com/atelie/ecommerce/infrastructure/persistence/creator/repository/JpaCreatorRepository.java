package com.atelie.ecommerce.infrastructure.persistence.creator.repository;

import com.atelie.ecommerce.infrastructure.persistence.creator.entity.CreatorEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JpaCreatorRepository extends JpaRepository<CreatorEntity, UUID> {

    Optional<CreatorEntity> findByUserId(UUID userId);

    Optional<CreatorEntity> findByCode(String code);

    boolean existsByUserId(UUID userId);

    boolean existsByCode(String code);

    org.springframework.data.domain.Page<CreatorEntity> findByStatus(String status, org.springframework.data.domain.Pageable pageable);
}
