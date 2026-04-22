package com.atelie.ecommerce.infrastructure.persistence.feature;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface JpaFeatureFlagRepository extends JpaRepository<FeatureFlagEntity, UUID> {
	Optional<FeatureFlagEntity> findByFlagKey(String flagKey);
}
