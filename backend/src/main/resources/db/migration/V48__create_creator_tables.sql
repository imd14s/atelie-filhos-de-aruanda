-- V48__create_creator_tables.sql
-- Creator Program Tables for affiliate/commission system

-- Tabela principal de creators
CREATE TABLE IF NOT EXISTS creators (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    code VARCHAR(20) UNIQUE NOT NULL,
    commission_rate DECIMAL(5,2) NOT NULL DEFAULT 10.00,
    applied_at TIMESTAMP,
    approved_at TIMESTAMP,
    rejected_at TIMESTAMP,
    suspended_at TIMESTAMP,
    rejection_reason TEXT,
    suspension_reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_creator_user UNIQUE (user_id),
    CONSTRAINT fk_creator_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_commission_rate CHECK (commission_rate >= 0 AND commission_rate <= 50),
    CONSTRAINT chk_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'SUSPENDED'))
);

-- Tabela de cupons vinculados aos creators
CREATE TABLE IF NOT EXISTS creator_coupons (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    creator_id UUID NOT NULL,
    coupon_id UUID NOT NULL,
    discount_percentage DECIMAL(5,2) NOT NULL DEFAULT 5.00,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_creator_coupon UNIQUE (creator_id, coupon_id),
    CONSTRAINT fk_creator_coupon_creator FOREIGN KEY (creator_id) REFERENCES creators(id) ON DELETE CASCADE,
    CONSTRAINT fk_creator_coupon_coupon FOREIGN KEY (coupon_id) REFERENCES coupons(id) ON DELETE CASCADE,
    CONSTRAINT chk_discount_percentage CHECK (discount_percentage >= 0 AND discount_percentage <= 5)
);

-- Tabela de comissoes dos creators
CREATE TABLE IF NOT EXISTS creator_commissions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    creator_id UUID NOT NULL,
    order_id UUID NOT NULL,
    value DECIMAL(19,2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    available_at TIMESTAMP,
    paid_at TIMESTAMP,
    cancelled_at TIMESTAMP,
    cancellation_reason TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_commission_creator FOREIGN KEY (creator_id) REFERENCES creators(id) ON DELETE CASCADE,
    CONSTRAINT fk_commission_order FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    CONSTRAINT chk_commission_value CHECK (value >= 0),
    CONSTRAINT chk_commission_status CHECK (status IN ('PENDING', 'AVAILABLE', 'PAID', 'CANCELLED'))
);

-- Tabela de mensagens de suporte dos creators
CREATE TABLE IF NOT EXISTS creator_support_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    creator_id UUID NOT NULL,
    message TEXT NOT NULL,
    response TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    responded_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_support_creator FOREIGN KEY (creator_id) REFERENCES creators(id) ON DELETE CASCADE,
    CONSTRAINT chk_support_status CHECK (status IN ('PENDING', 'ANSWERED', 'CLOSED'))
);

-- Indices para performance
CREATE INDEX IF NOT EXISTS idx_creators_user_id ON creators(user_id);
CREATE INDEX IF NOT EXISTS idx_creators_status ON creators(status);
CREATE INDEX IF NOT EXISTS idx_creators_code ON creators(code);
CREATE INDEX IF NOT EXISTS idx_creator_commissions_creator_id ON creator_commissions(creator_id);
CREATE INDEX IF NOT EXISTS idx_creator_commissions_order_id ON creator_commissions(order_id);
CREATE INDEX IF NOT EXISTS idx_creator_commissions_status ON creator_commissions(status);
CREATE INDEX IF NOT EXISTS idx_creator_coupons_creator_id ON creator_coupons(creator_id);
CREATE INDEX IF NOT EXISTS idx_creator_support_creator_id ON creator_support_messages(creator_id);
CREATE INDEX IF NOT EXISTS idx_creator_support_status ON creator_support_messages(status);
