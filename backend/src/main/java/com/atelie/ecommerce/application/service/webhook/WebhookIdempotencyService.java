package com.atelie.ecommerce.application.service.webhook;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.atelie.ecommerce.infrastructure.persistence.webhook.JpaWebhookEventRepository;
import com.atelie.ecommerce.infrastructure.persistence.webhook.WebhookEventEntity;

/**
 * Encapsulates the "has this webhook been processed?" guard. Callers consult
 * {@link #alreadyProcessed} before doing any side-effectful work and persist
 * the event afterwards via {@link #markProcessed}. The (provider, dataId)
 * UNIQUE constraint on the table is the source of truth for races between
 * concurrent retries from the same provider.
 */
@Service
public class WebhookIdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(WebhookIdempotencyService.class);

    private final JpaWebhookEventRepository repository;

    public WebhookIdempotencyService(JpaWebhookEventRepository repository) {
        this.repository = repository;
    }

    /**
     * Returns true if an event with the same provider+dataId has already been
     * persisted. Callers should short-circuit and return success without doing
     * any side effects when this is true.
     */
    @Transactional(readOnly = true)
    public boolean alreadyProcessed(String provider, String dataId) {
        if (provider == null || dataId == null) {
            return false;
        }
        return repository.existsByProviderAndDataId(provider, dataId);
    }

    /**
     * Persists the fact that a webhook event was processed. If a concurrent
     * caller persisted the same (provider, dataId) first, the UNIQUE constraint
     * fires and we swallow the conflict — exactly one processing wins, the
     * other is a duplicate.
     *
     * @param provider    name of the source provider (e.g. "MERCADO_PAGO")
     * @param dataId      provider-specific event identifier
     * @param requestId   provider request-id header (telemetry only, may be null)
     * @param payloadHash SHA-256 hex of the payload (may be null)
     * @param result      short outcome label ("SUCCESS", "SKIPPED", "ERROR")
     */
    @Transactional
    public void markProcessed(String provider, String dataId, String requestId, String payloadHash, String result) {
        if (provider == null || dataId == null) {
            return;
        }
        try {
            repository.save(new WebhookEventEntity(UUID.randomUUID(), provider, dataId, requestId, payloadHash, result));
        } catch (DataIntegrityViolationException duplicate) {
            log.info("Webhook event already recorded by a concurrent caller: provider={} dataId={}", provider, dataId);
        }
    }
}
