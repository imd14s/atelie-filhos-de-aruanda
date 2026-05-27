package com.atelie.ecommerce.infrastructure.persistence.webhook;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Persistence record of a webhook event that the system already processed.
 * Used by WebhookIdempotencyService to dedupe MP and other provider retries.
 * The (provider, dataId) UNIQUE constraint is the database-level guarantee.
 */
@Entity
@Table(name = "webhook_processed_events", uniqueConstraints = {
        @UniqueConstraint(name = "uq_webhook_event", columnNames = { "provider", "data_id" })
})
public class WebhookEventEntity {

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "provider", nullable = false, length = 50)
    private String provider;

    @Column(name = "data_id", nullable = false, length = 255)
    private String dataId;

    @Column(name = "request_id", length = 255)
    private String requestId;

    @Column(name = "payload_hash", length = 64)
    private String payloadHash;

    @Column(name = "result", length = 50)
    private String result;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt = Instant.now();

    public WebhookEventEntity() {
    }

    public WebhookEventEntity(UUID id, String provider, String dataId, String requestId, String payloadHash,
            String result) {
        this.id = id;
        this.provider = provider;
        this.dataId = dataId;
        this.requestId = requestId;
        this.payloadHash = payloadHash;
        this.result = result;
        this.processedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }
    public String getDataId() { return dataId; }
    public void setDataId(String dataId) { this.dataId = dataId; }
    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }
    public String getPayloadHash() { return payloadHash; }
    public void setPayloadHash(String payloadHash) { this.payloadHash = payloadHash; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public Instant getProcessedAt() { return processedAt; }
    public void setProcessedAt(Instant processedAt) { this.processedAt = processedAt; }
}
