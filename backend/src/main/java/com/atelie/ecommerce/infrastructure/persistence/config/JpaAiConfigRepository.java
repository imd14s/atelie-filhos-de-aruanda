package com.atelie.ecommerce.infrastructure.persistence.config;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.atelie.ecommerce.infrastructure.persistence.config.AiConfigEntity;

@Repository
public interface JpaAiConfigRepository extends JpaRepository<AiConfigEntity, UUID> {
    Optional<AiConfigEntity> findByNomeIaIgnoreCase(String nomeIa);
}
