-- =============================================================================
-- V21 - Emissão de NF-e (modelo 55) direto na Sefaz
-- -----------------------------------------------------------------------------
-- fiscal_settings : configuração única do emissor (emitente, padrões fiscais,
--                   numeração, ambiente, emissão automática e certificado A1
--                   criptografado).
-- fiscal_invoices : notas emitidas a partir de pedidos ou de vendas manuais,
--                   com XML autorizado guardado para geração do DANFE.
-- product_variants.ncm : NCM lembrado por variante para próximas emissões.
-- =============================================================================

CREATE TABLE IF NOT EXISTS public.fiscal_settings (
    id                        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    automatic_emission        BOOLEAN      NOT NULL DEFAULT FALSE,
    environment               VARCHAR(20)  NOT NULL DEFAULT 'HOMOLOGATION',
    invoice_series            INTEGER      NOT NULL DEFAULT 1,
    next_invoice_number       BIGINT       NOT NULL DEFAULT 1,
    legal_name                VARCHAR(60),
    trade_name                VARCHAR(60),
    company_document          VARCHAR(14),
    state_registration        VARCHAR(14),
    street                    VARCHAR(60),
    street_number             VARCHAR(60),
    complement                VARCHAR(60),
    district                  VARCHAR(60),
    city_name                 VARCHAR(60),
    city_ibge_code            VARCHAR(7),
    state_code                VARCHAR(2),
    zip_code                  VARCHAR(8),
    phone                     VARCHAR(14),
    default_ncm               VARCHAR(8),
    operation_nature          VARCHAR(60)  NOT NULL DEFAULT 'Venda de mercadoria',
    additional_info           VARCHAR(2000),
    certificate_pfx_enc       TEXT,
    certificate_password_enc  TEXT,
    certificate_holder        VARCHAR(255),
    certificate_expires_at    TIMESTAMPTZ,
    created_at                TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at                TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_fiscal_settings_environment CHECK (environment IN ('HOMOLOGATION', 'PRODUCTION')),
    CONSTRAINT chk_fiscal_settings_series CHECK (invoice_series BETWEEN 0 AND 999),
    CONSTRAINT chk_fiscal_settings_number CHECK (next_invoice_number BETWEEN 1 AND 999999999)
);

INSERT INTO public.fiscal_settings (id)
SELECT gen_random_uuid()
WHERE NOT EXISTS (SELECT 1 FROM public.fiscal_settings);

CREATE TABLE IF NOT EXISTS public.fiscal_invoices (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    source_type         VARCHAR(20)   NOT NULL,
    order_id            UUID REFERENCES public.orders (id) ON DELETE SET NULL,
    manual_sale_id      UUID REFERENCES public.manual_sales (id) ON DELETE SET NULL,
    source_reference    VARCHAR(60)   NOT NULL,
    environment         VARCHAR(20)   NOT NULL,
    invoice_series      INTEGER       NOT NULL,
    invoice_number      BIGINT        NOT NULL,
    access_key          VARCHAR(44),
    protocol_number     VARCHAR(20),
    status              VARCHAR(20)   NOT NULL,
    status_code         VARCHAR(10),
    status_message      VARCHAR(1000),
    recipient_name      VARCHAR(60),
    recipient_document  VARCHAR(14),
    total_amount        NUMERIC(15, 2) NOT NULL DEFAULT 0,
    authorized_xml      TEXT,
    draft_json          TEXT,
    issued_at           TIMESTAMPTZ,
    canceled_at         TIMESTAMPTZ,
    cancel_reason       VARCHAR(255),
    created_by          VARCHAR(255),
    created_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT chk_fiscal_invoices_source CHECK (source_type IN ('ORDER', 'MANUAL_SALE')),
    CONSTRAINT chk_fiscal_invoices_status CHECK (status IN ('PROCESSING', 'AUTHORIZED', 'REJECTED', 'FAILED', 'CANCELED')),
    CONSTRAINT chk_fiscal_invoices_environment CHECK (environment IN ('HOMOLOGATION', 'PRODUCTION'))
);

CREATE INDEX IF NOT EXISTS idx_fiscal_invoices_order_id ON public.fiscal_invoices (order_id);
CREATE INDEX IF NOT EXISTS idx_fiscal_invoices_manual_sale_id ON public.fiscal_invoices (manual_sale_id);
CREATE INDEX IF NOT EXISTS idx_fiscal_invoices_created_at ON public.fiscal_invoices (created_at DESC);

-- Número/série não podem se repetir no mesmo ambiente.
CREATE UNIQUE INDEX IF NOT EXISTS uq_fiscal_invoices_number
    ON public.fiscal_invoices (environment, invoice_series, invoice_number);

-- Uma única nota "viva" (em processamento ou autorizada) por origem e ambiente.
CREATE UNIQUE INDEX IF NOT EXISTS uq_fiscal_invoices_active_source
    ON public.fiscal_invoices (source_type, source_reference, environment)
    WHERE status IN ('PROCESSING', 'AUTHORIZED');

ALTER TABLE public.product_variants ADD COLUMN IF NOT EXISTS ncm VARCHAR(8);
