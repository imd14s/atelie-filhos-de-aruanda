-- Idempotency table for external webhook events (e.g. Mercado Pago notifications).
-- Constraint UNIQUE (provider, data_id) lets the database itself reject duplicates
-- atomically; the service code falls back to "already processed" on conflict.
CREATE TABLE webhook_processed_events (
    id UUID PRIMARY KEY,
    provider VARCHAR(50) NOT NULL,
    data_id VARCHAR(255) NOT NULL,
    request_id VARCHAR(255),
    payload_hash VARCHAR(64),
    result VARCHAR(50),
    processed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_webhook_event UNIQUE (provider, data_id)
);

CREATE INDEX idx_webhook_processed_at ON webhook_processed_events (processed_at);
