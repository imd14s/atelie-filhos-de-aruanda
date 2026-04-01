-- V43__create_staff_notification_configs.sql
CREATE TABLE IF NOT EXISTS staff_notification_configs (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    event_type VARCHAR(50) NOT NULL,
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_user_event UNIQUE (user_id, event_type),
    CONSTRAINT fk_staff_notif_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);
