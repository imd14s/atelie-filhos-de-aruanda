-- =============================================================================
-- V1__init_schema.sql
-- SCHEMA DEFINITIVO E SINCRONIZADO (CONSOLIDADO V1-V34)
-- Corrigido para evitar SchemaManagementException (Hibernate 6)
-- Versão Finalizada após Auditoria de Entidades
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. CONFIGURAÇÕES E SISTEMA
CREATE TABLE system_config (
    config_key VARCHAR(100) PRIMARY KEY,
    config_value TEXT,
    config_json TEXT, -- String no Java
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE feature_flags (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    key VARCHAR(255) NOT NULL UNIQUE,
    flag_key VARCHAR(255) UNIQUE, 
    description VARCHAR(512),
    active BOOLEAN NOT NULL DEFAULT FALSE,
    enabled BOOLEAN DEFAULT FALSE, 
    value_json TEXT,
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE configuracoes_ia (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    nome_ia VARCHAR(255) NOT NULL,
    api_key VARCHAR(255) NOT NULL,
    pre_prompt TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 2. USUÁRIOS E SEGURANÇA
CREATE TABLE users (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255),
    role VARCHAR(20) NOT NULL DEFAULT 'CUSTOMER',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    verification_token VARCHAR(255),
    reset_password_token VARCHAR(255),
    reset_password_expires_at TIMESTAMP,
    mp_customer_id VARCHAR(100),
    photo_url VARCHAR(512),
    google_id VARCHAR(255),
    subscribed_newsletter BOOLEAN DEFAULT FALSE,
    cellphone VARCHAR(20),
    document VARCHAR(20),     -- Novo Campo
    document_type VARCHAR(20), -- Novo Campo
    birth_date DATE,
    gender VARCHAR(20),
    verification_sent_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(), -- LocalDateTime
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()  -- LocalDateTime
);

CREATE TABLE user_addresses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    label VARCHAR(255) NOT NULL,
    street VARCHAR(255) NOT NULL,
    number VARCHAR(128) NOT NULL,
    complement VARCHAR(255),
    neighborhood VARCHAR(255) NOT NULL,
    city VARCHAR(255) NOT NULL,
    state VARCHAR(2) NOT NULL,
    zip_code VARCHAR(10) NOT NULL,
    is_default BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 3. CATÁLOGO E PRODUTOS
CREATE TABLE categories (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL UNIQUE,
    slug VARCHAR(255) UNIQUE,
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE products (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    category_id UUID REFERENCES categories(id) ON DELETE SET NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    alert_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    parent_variant_id UUID,
    last_notified_price DECIMAL(19,2),
    slug VARCHAR(255) UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE product_variants (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    sku VARCHAR(255) NOT NULL UNIQUE,
    gtin VARCHAR(255),
    name VARCHAR(255),
    description TEXT,
    price DECIMAL(19,2),
    original_price DECIMAL(19,2),
    stock_quantity INTEGER NOT NULL DEFAULT 0,
    weight DECIMAL(19,2),
    height DECIMAL(19,2),
    width DECIMAL(19,2),
    length DECIMAL(19,2),
    color VARCHAR(255),
    size VARCHAR(255),
    is_main BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE product_media (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    variant_id UUID REFERENCES product_variants(id) ON DELETE SET NULL,
    url VARCHAR(512) NOT NULL,
    type VARCHAR(100) NOT NULL DEFAULT 'IMAGE', -- IMAGE, VIDEO (V2: VARCHAR 20 -> 100)
    is_cover BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 4. VENDAS E CHECKOUT
CREATE TABLE orders (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    customer_name VARCHAR(255),
    customer_email VARCHAR(255),
    customer_phone VARCHAR(50), -- V2: VARCHAR 20 -> 50
    customer_document VARCHAR(255),
    status VARCHAR(100) NOT NULL, -- V2: VARCHAR 50 -> 100
    total_amount DECIMAL(19,2) NOT NULL,
    payment_method VARCHAR(100),
    discount DECIMAL(19,2),
    source VARCHAR(255), -- V2: VARCHAR 50 -> 255
    external_id VARCHAR(255),
    utm_source VARCHAR(255),
    utm_medium VARCHAR(255),
    utm_campaign VARCHAR(255),
    shipping_street VARCHAR(255),
    shipping_number VARCHAR(128),
    shipping_complement VARCHAR(255),
    shipping_neighborhood VARCHAR(255),
    shipping_city VARCHAR(255),
    shipping_state VARCHAR(2),
    shipping_zip_code VARCHAR(10),
    shipping_cost DECIMAL(19,2),
    shipping_provider VARCHAR(255),
    shipping_service_id VARCHAR(255),
    label_url_me VARCHAR(512),
    label_url_custom VARCHAR(512),
    invoice_url VARCHAR(512),
    tracking_code VARCHAR(100),
    shipping_id_external VARCHAR(255),
    document_expiry_date TIMESTAMP,
    cancel_reason VARCHAR(500),
    payment_external_id VARCHAR(255),
    refund_id VARCHAR(255),
    reverse_tracking_code VARCHAR(100),
    installments INTEGER,
    coupon_code VARCHAR(100),
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE order_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_name VARCHAR(255) NOT NULL,
    product_sku VARCHAR(255),
    product_image_url VARCHAR(512),
    product_id UUID REFERENCES products(id) ON DELETE SET NULL,
    variant_id UUID REFERENCES product_variants(id) ON DELETE SET NULL,
    quantity INTEGER NOT NULL,
    unit_price DECIMAL(19,2) NOT NULL,
    total_price DECIMAL(19,2) NOT NULL,
    discount DECIMAL(19,2)
);

CREATE TABLE carts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE cart_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cart_id UUID NOT NULL REFERENCES carts(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id),
    variant_id UUID REFERENCES product_variants(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    added_at TIMESTAMP DEFAULT NOW()
);

-- 5. PROVEDORES E INTEGRAÇÕES (RESOLVE ERRO 500)
CREATE TABLE service_providers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_type VARCHAR(40) NOT NULL,
    code VARCHAR(80) NOT NULL,
    name VARCHAR(160) NOT NULL,
    description VARCHAR(512),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    priority INTEGER NOT NULL DEFAULT 0,
    driver_key VARCHAR(160) NOT NULL,
    health_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    CONSTRAINT ux_service_providers_type_code UNIQUE (service_type, code)
);

CREATE TABLE service_provider_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider_id UUID REFERENCES service_providers(id) ON DELETE CASCADE,
    environment VARCHAR(20) NOT NULL,
    config_json JSON NOT NULL,
    secrets_ref VARCHAR(200),
    version INTEGER NOT NULL DEFAULT 1,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE service_routing_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    service_type VARCHAR(40) NOT NULL,
    provider_code VARCHAR(80) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    priority INTEGER NOT NULL DEFAULT 0,
    match_json JSONB NOT NULL DEFAULT '{}',
    behavior_json JSONB,
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE payment_providers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255),
    enabled BOOLEAN DEFAULT FALSE,
    config JSONB,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE shipping_providers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255),
    enabled BOOLEAN DEFAULT FALSE,
    config JSONB,
    rules JSONB,
    headers JSONB,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE marketplace_integrations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    platform VARCHAR(50),
    provider VARCHAR(50) UNIQUE, 
    account_name VARCHAR(255),
    external_seller_id VARCHAR(255),
    encrypted_credentials TEXT,
    auth_payload TEXT,
    api_key TEXT,
    api_secret TEXT,
    access_token TEXT,
    refresh_token TEXT,
    expires_at TIMESTAMP,
    active BOOLEAN DEFAULT TRUE,
    is_active BOOLEAN DEFAULT TRUE, 
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE product_integrations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    integration_id UUID NOT NULL REFERENCES marketplace_integrations(id) ON DELETE CASCADE,
    external_product_id VARCHAR(255),
    sku_external VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE product_marketplaces (
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    provider_id UUID NOT NULL REFERENCES service_providers(id) ON DELETE CASCADE,
    PRIMARY KEY (product_id, provider_id)
);

CREATE TABLE fiscal_integrations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    provider_name VARCHAR(50) NOT NULL UNIQUE,
    api_key TEXT NOT NULL,
    api_url VARCHAR(255),
    settings_json JSON DEFAULT '{}',
    active BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 6. ASSINATURAS
CREATE TABLE subscription_plans (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    type VARCHAR(255) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    detailed_description TEXT,
    image_url VARCHAR(500),
    base_price DECIMAL(10,2),
    min_products INTEGER DEFAULT 1,
    max_products INTEGER DEFAULT 10,
    is_coupon_pack BOOLEAN DEFAULT FALSE,
    coupon_bundle_count INTEGER DEFAULT 0,
    coupon_discount_percentage DECIMAL(5,2) DEFAULT 0,
    coupon_validity_days INTEGER DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE subscription_frequency_rules (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    plan_id UUID NOT NULL REFERENCES subscription_plans(id) ON DELETE CASCADE,
    frequency VARCHAR(255) NOT NULL,
    discount_percentage DECIMAL(5,2)
);

CREATE TABLE subscription_plan_products (
    plan_id UUID NOT NULL REFERENCES subscription_plans(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    quantity INTEGER NOT NULL DEFAULT 1,
    PRIMARY KEY (plan_id, product_id)
);

CREATE TABLE subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    plan_id UUID NOT NULL REFERENCES subscription_plans(id),
    frequency VARCHAR(255) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    total_price DECIMAL(10,2) NOT NULL,
    plan_name VARCHAR(255) NOT NULL,
    next_billing_at TIMESTAMP NOT NULL,
    last_billing_at TIMESTAMP,
    card_token VARCHAR(500),
    shipping_address_id UUID REFERENCES user_addresses(id),
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE subscription_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    subscription_id UUID NOT NULL REFERENCES subscriptions(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id),
    variant_id UUID REFERENCES product_variants(id),
    quantity INTEGER NOT NULL,
    unit_price DECIMAL(10,2) NOT NULL
);

CREATE TABLE product_subscriptions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    product_id UUID NOT NULL REFERENCES products(id),
    frequency_days INTEGER NOT NULL,
    next_delivery DATE NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    price DECIMAL(10,2) NOT NULL,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

-- 7. MARKETING E E-MAIL
CREATE TABLE coupons (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    code VARCHAR(100) NOT NULL UNIQUE,
    type VARCHAR(50) NOT NULL,
    value DECIMAL(19,2) NOT NULL,
    start_date TIMESTAMP,
    end_date TIMESTAMP,
    usage_limit INTEGER,
    usage_limit_per_user INTEGER,
    min_purchase_value DECIMAL(19,2),
    owner_id UUID,
    used_count INTEGER DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE coupon_products (
    coupon_id UUID NOT NULL REFERENCES coupons(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE
);

CREATE TABLE coupon_usages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    coupon_id UUID NOT NULL REFERENCES coupons(id) ON DELETE CASCADE,
    user_id UUID NOT NULL,
    order_id UUID NOT NULL,
    used_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE abandoned_cart_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    active BOOLEAN NOT NULL DEFAULT FALSE,
    enabled BOOLEAN DEFAULT FALSE, 
    wait_time_minutes INTEGER NOT NULL DEFAULT 60,
    email_template_id UUID,
    max_reminders INTEGER NOT NULL DEFAULT 1,
    coupon_id UUID REFERENCES coupons(id) ON DELETE SET NULL,
    triggers JSON,
    metadata JSON,
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE email_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    mail_host VARCHAR(255) NOT NULL,
    mail_port INTEGER NOT NULL,
    mail_username VARCHAR(255),
    mail_password VARCHAR(255),
    mail_sender_address VARCHAR(255) NOT NULL,
    mail_sender_name VARCHAR(255) NOT NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE email_signatures (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    owner_name VARCHAR(255),
    role VARCHAR(255),
    store_name VARCHAR(255),
    whatsapp VARCHAR(255),
    email VARCHAR(255),
    store_url VARCHAR(255),
    logo_url TEXT,
    motto VARCHAR(255),
    is_default BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE email_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    slug VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    signature_id UUID REFERENCES email_signatures(id),
    automation_type VARCHAR(50),
    automation_description TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE email_campaigns (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    total_recipients INTEGER DEFAULT 0,
    sent_count INTEGER DEFAULT 0,
    audience VARCHAR(255),
    signature_id UUID REFERENCES email_signatures(id),
    scheduled_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE newsletter_subscribers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    email VARCHAR(255) NOT NULL UNIQUE,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    verification_token VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    subscribed_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE email_queue (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient VARCHAR(255) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    priority VARCHAR(20) NOT NULL,
    status VARCHAR(20) NOT NULL,
    type VARCHAR(50),
    scheduled_at TIMESTAMP,
    sent_at TIMESTAMP,
    last_attempt_at TIMESTAMP,
    retry_count INTEGER DEFAULT 0,
    last_error TEXT,
    campaign_id UUID,
    signature_id UUID,
    created_at TIMESTAMP DEFAULT NOW()
);

-- 8. ESTOQUE, REVIEWS E ANALYTICS
CREATE TABLE inventory_movements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES products(id),
    variant_id UUID,
    type VARCHAR(100) NOT NULL, -- V2: VARCHAR 50 -> 100
    quantity INTEGER NOT NULL,
    reason TEXT,
    reference_id VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE reviews (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    order_id UUID REFERENCES orders(id) ON DELETE SET NULL,
    rating INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
    comment VARCHAR(300),
    reply TEXT, 
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING', 
    ai_moderation_score DECIMAL(3,2),
    user_name VARCHAR(255),
    user_email VARCHAR(255),
    product_name VARCHAR(255),
    product_sku VARCHAR(255),
    product_image_url VARCHAR(512),
    is_anonymous BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE review_media (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    review_id UUID NOT NULL REFERENCES reviews(id) ON DELETE CASCADE,
    url VARCHAR(512) NOT NULL,
    type VARCHAR(100) NOT NULL DEFAULT 'IMAGE', -- V2: VARCHAR 20 -> 100
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE analytics_events (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_type VARCHAR(100) NOT NULL, -- V2: VARCHAR 50 -> 100
    product_id UUID REFERENCES products(id) ON DELETE SET NULL,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    session_id VARCHAR(255),
    device_type VARCHAR(255), -- V2: VARCHAR 50 -> 255
    browser VARCHAR(512), -- V2: VARCHAR 50 -> 512
    country VARCHAR(100),
    state VARCHAR(100),
    city VARCHAR(100),
    metadata JSONB, -- AnalyticsEventEntity tem columnDefinition = "jsonb"
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    performed_by_user_id VARCHAR(255), 
    performed_by_user_name VARCHAR(255), 
    performed_by_user_email VARCHAR(255), 
    action VARCHAR(255) NOT NULL,
    resource VARCHAR(255) NOT NULL, 
    resource_id VARCHAR(255),
    details TEXT,
    ip_address VARCHAR(45),
    tenant_id VARCHAR(255),
    timestamp TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE customer_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    reply TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    replied_at TIMESTAMP,
    replied BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE media_assets (
    id BIGSERIAL PRIMARY KEY,
    type VARCHAR(16) NOT NULL,
    storage_key VARCHAR(512) NOT NULL UNIQUE,
    original_filename VARCHAR(255),
    mime_type VARCHAR(128) NOT NULL,
    size_bytes BIGINT NOT NULL,
    checksum_sha256 VARCHAR(64),
    is_public BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE product_questions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id),
    product_id UUID NOT NULL REFERENCES products(id),
    question TEXT NOT NULL,
    answer TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    answered_at TIMESTAMP
);

CREATE TABLE product_favorites (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, product_id)
);

CREATE TABLE product_view_history (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    viewed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, product_id)
);

-- 9. ÍNDICES E PERFORMANCE
CREATE INDEX idx_products_slug ON products(slug);
CREATE INDEX idx_products_category ON products(category_id);
CREATE INDEX idx_variants_sku ON product_variants(sku);
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_orders_user ON orders(user_id);
CREATE INDEX idx_orders_status ON orders(status);
CREATE INDEX idx_order_items_order ON order_items(order_id);
CREATE INDEX idx_analytics_created ON analytics_events(created_at);
CREATE INDEX idx_email_queue_status ON email_queue(status);
CREATE INDEX idx_reviews_product ON reviews(product_id);
CREATE INDEX idx_inventory_product ON inventory_movements(product_id);

-- Constraints de Unicidade Críticas
CREATE UNIQUE INDEX idx_product_variant_main ON product_variants (product_id) WHERE (is_main = true);
CREATE UNIQUE INDEX idx_product_media_cover ON product_media (variant_id) WHERE (is_cover = true);
