package com.atelie.ecommerce.infrastructure.persistence.media;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.atelie.ecommerce.infrastructure.persistence.media.MediaAssetEntity;

public interface JpaMediaAssetRepository extends JpaRepository<MediaAssetEntity, Long> {
    Optional<MediaAssetEntity> findByStorageKey(String storageKey);
}
