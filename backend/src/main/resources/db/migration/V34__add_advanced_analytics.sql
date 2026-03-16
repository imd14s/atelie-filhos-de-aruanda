-- V34__add_advanced_analytics.sql
-- Adiciona suporte para métricas avançadas e demografia

-- 1. Atualização da tabela de usuários com campos demográficos
ALTER TABLE users 
ADD COLUMN birth_date DATE,
ADD COLUMN gender VARCHAR(20);

-- 2. Criação da tabela de eventos de analytics
CREATE TABLE analytics_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type VARCHAR(50) NOT NULL, -- VIEW, CART_ADD, PURCHASE, FULLSCREEN, MOUSE_STAY
    product_id UUID REFERENCES products(id) ON DELETE SET NULL,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    session_id VARCHAR(255),
    device_type VARCHAR(20),     -- MOBILE, DESKTOP, TABLET
    browser VARCHAR(50),
    country VARCHAR(100),
    state VARCHAR(100),
    city VARCHAR(100),
    metadata JSONB,              -- Dados extras (ex: tempo de permanência)
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 3. Índices para performance
CREATE INDEX idx_analytics_events_type ON analytics_events(event_type);
CREATE INDEX idx_analytics_events_product ON analytics_events(product_id);
CREATE INDEX idx_analytics_events_user ON analytics_events(user_id);
CREATE INDEX idx_analytics_events_created ON analytics_events(created_at);
