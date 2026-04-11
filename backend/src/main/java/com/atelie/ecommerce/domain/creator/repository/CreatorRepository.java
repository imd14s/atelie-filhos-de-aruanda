package com.atelie.ecommerce.domain.creator.repository;

import com.atelie.ecommerce.domain.creator.model.Creator;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CreatorRepository {
    Optional<Creator> findById(UUID id);
    Optional<Creator> findByUserId(UUID userId);
    Optional<Creator> findByCode(String code);
    Creator save(Creator creator);
    boolean existsByUserId(UUID userId);
    boolean existsByCode(String code);
    List<Creator> findAll();
    List<Creator> findByStatus(String status);
    org.springframework.data.domain.Page<Creator> findAll(String status, org.springframework.data.domain.Pageable pageable);
}
