-- V70__create_subscription_management_tables.sql
-- Cria as 5 tabelas de gerenciamento de assinatura que existem como
-- entidades JPA mas nunca foram materializadas no schema. Também adiciona
-- as colunas extras em subscriptions e subscription_plans que a entidade
-- mapeia mas o V1 não criou.
--
-- Em dev com ddl-auto=update, o Hibernate já criou tudo silenciosamente.
-- Esta migration garante consistência em prod (ddl-auto=validate).

-- 1) subscription_plan_templates ----------------------------------------------
CREATE TABLE IF NOT EXISTS subscription_plan_templates (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    plan_id UUID NOT NULL REFERENCES subscription_plans(id) ON DELETE CASCADE,
    min_products INTEGER DEFAULT 1,
    max_products INTEGER DEFAULT 10,
    base_price DECIMAL(10,2),
    pre_selected_product_ids TEXT,
    available_frequencies TEXT,
    allow_customization BOOLEAN DEFAULT TRUE,
    require_approval BOOLEAN DEFAULT FALSE,
    description TEXT,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_subscription_plan_templates_plan_id
    ON subscription_plan_templates(plan_id);

-- 2) subscription_customizations ----------------------------------------------
CREATE TABLE IF NOT EXISTS subscription_customizations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    template_id UUID NOT NULL REFERENCES subscription_plan_templates(id) ON DELETE CASCADE,
    plan_id UUID NOT NULL REFERENCES subscription_plans(id) ON DELETE CASCADE,
    selected_product_ids TEXT,
    frequency VARCHAR(50),
    quantity INTEGER DEFAULT 1,
    calculated_total DECIMAL(10,2),
    base_price DECIMAL(10,2),
    discount_amount DECIMAL(10,2),
    shipping_cost DECIMAL(10,2),
    status VARCHAR(50) DEFAULT 'DRAFT',
    notes TEXT,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_subscription_customizations_user_id
    ON subscription_customizations(user_id);

-- 3) subscription_address_history ---------------------------------------------
CREATE TABLE IF NOT EXISTS subscription_address_history (
    id UUID PRIMARY KEY,
    subscription_id UUID NOT NULL,
    address_id UUID NOT NULL,
    cep VARCHAR(20) NOT NULL,
    street VARCHAR(255),
    city VARCHAR(100),
    state VARCHAR(100),
    used_at TIMESTAMP NOT NULL DEFAULT NOW(),
    is_current BOOLEAN DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_subscription_address_history_subscription_id
    ON subscription_address_history(subscription_id);

-- 4) subscription_shipping_configs --------------------------------------------
CREATE TABLE IF NOT EXISTS subscription_shipping_configs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    subscription_id UUID NOT NULL UNIQUE REFERENCES subscriptions(id) ON DELETE CASCADE,
    admin_pays_shipping BOOLEAN DEFAULT FALSE,
    shipping_cost DECIMAL(10,2) DEFAULT 0,
    include_in_total BOOLEAN DEFAULT TRUE,
    shipping_provider VARCHAR(100),
    shipping_service_id VARCHAR(100),
    tracking_code VARCHAR(255),
    label_url VARCHAR(500),
    estimated_delivery_days INTEGER,
    created_at TIMESTAMP DEFAULT NOW(),
    updated_at TIMESTAMP DEFAULT NOW()
);

-- 5) subscription_coupons -----------------------------------------------------
CREATE TABLE IF NOT EXISTS subscription_coupons (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    subscription_id UUID NOT NULL REFERENCES subscriptions(id) ON DELETE CASCADE,
    code VARCHAR(255) NOT NULL UNIQUE,
    discount_percentage DECIMAL(5,2) DEFAULT 0,
    discount_fixed DECIMAL(10,2) DEFAULT 0,
    validity_days INTEGER DEFAULT 30,
    expires_at TIMESTAMP,
    usage_count INTEGER DEFAULT 0,
    max_usage_count INTEGER DEFAULT 1,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    used_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_subscription_coupons_subscription_id
    ON subscription_coupons(subscription_id);

-- 6) Colunas extras em subscriptions ------------------------------------------
ALTER TABLE subscriptions
    ADD COLUMN IF NOT EXISTS current_period_start TIMESTAMP,
    ADD COLUMN IF NOT EXISTS current_period_end TIMESTAMP,
    ADD COLUMN IF NOT EXISTS cancel_at_period_end BOOLEAN DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS cancelled_at TIMESTAMP,
    ADD COLUMN IF NOT EXISTS payment_status VARCHAR(50),
    ADD COLUMN IF NOT EXISTS mercado_pago_subscription_id VARCHAR(255),
    ADD COLUMN IF NOT EXISTS use_dynamic_address BOOLEAN DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS dynamic_address_id UUID;

-- 7) Coluna extra em subscription_plans ---------------------------------------
ALTER TABLE subscription_plans
    ADD COLUMN IF NOT EXISTS content_type VARCHAR(50) DEFAULT 'PRODUCTS_ONLY';
