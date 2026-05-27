package com.atelie.ecommerce.infrastructure.persistence.webhook;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Spring Data repository for WebhookEventEntity. Used by WebhookIdempotencyService.
 */
@Repository
public interface JpaWebhookEventRepository extends JpaRepository<WebhookEventEntity, UUID> {

    /** True if an event for (provider, dataId) has already been recorded. */
    boolean existsByProviderAndDataId(String provider, String dataId);
}
