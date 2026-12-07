-- =============================================================================
-- V22 - Cadastro único dos dados da empresa
-- -----------------------------------------------------------------------------
-- company_profile : linha única com identidade, endereço, contato e presença
--                   online da loja. Fonte única para frete, NF-e, e-mails, loja
--                   e SEO.
-- Os dados já informados são migrados de fiscal_settings (prioridade, pois já
-- passaram pela validação fiscal) e, no que faltar, do remetente do frete
-- (system_config.MELHOR_ENVIO_SELLER).
-- =============================================================================

CREATE TABLE IF NOT EXISTS public.company_profile (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    legal_name          VARCHAR(60),
    trade_name          VARCHAR(60),
    company_document    VARCHAR(14),
    state_registration  VARCHAR(14),
    owner_document      VARCHAR(11),
    street              VARCHAR(60),
    street_number       VARCHAR(60),
    complement          VARCHAR(60),
    district            VARCHAR(60),
    city_name           VARCHAR(60),
    city_ibge_code      VARCHAR(7),
    state_code          VARCHAR(2),
    zip_code            VARCHAR(8),
    contact_email       VARCHAR(120),
    phone               VARCHAR(14),
    whatsapp            VARCHAR(14),
    site_url            VARCHAR(255),
    logo_url            VARCHAR(500),
    instagram_url       VARCHAR(255),
    tiktok_url          VARCHAR(255),
    youtube_url         VARCHAR(255),
    marketplace_url     VARCHAR(255),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Converte texto vazio em nulo e mantém só dígitos (documentos, CEP, telefone).
CREATE OR REPLACE FUNCTION pg_temp.digits_or_null(value TEXT, max_length INTEGER)
RETURNS TEXT AS $$
    SELECT NULLIF(LEFT(regexp_replace(COALESCE(value, ''), '\D', '', 'g'), max_length), '')
$$ LANGUAGE sql IMMUTABLE;

CREATE OR REPLACE FUNCTION pg_temp.text_or_null(value TEXT, max_length INTEGER)
RETURNS TEXT AS $$
    SELECT NULLIF(LEFT(btrim(COALESCE(value, '')), max_length), '')
$$ LANGUAGE sql IMMUTABLE;

INSERT INTO public.company_profile (
    legal_name, trade_name, company_document, state_registration, owner_document,
    street, street_number, complement, district, city_name, city_ibge_code, state_code, zip_code,
    contact_email, phone)
SELECT
    COALESCE(pg_temp.text_or_null(fs.legal_name, 60), pg_temp.text_or_null(seller.data ->> 'name', 60)),
    pg_temp.text_or_null(fs.trade_name, 60),
    COALESCE(pg_temp.digits_or_null(fs.company_document, 14), pg_temp.digits_or_null(seller.data ->> 'company_document', 14)),
    COALESCE(pg_temp.digits_or_null(fs.state_registration, 14), pg_temp.digits_or_null(seller.data ->> 'state_register', 14)),
    pg_temp.digits_or_null(seller.data ->> 'document', 11),
    COALESCE(pg_temp.text_or_null(fs.street, 60), pg_temp.text_or_null(seller.data ->> 'address', 60)),
    COALESCE(pg_temp.text_or_null(fs.street_number, 60), pg_temp.text_or_null(seller.data ->> 'number', 60)),
    COALESCE(pg_temp.text_or_null(fs.complement, 60), pg_temp.text_or_null(seller.data ->> 'complement', 60)),
    COALESCE(pg_temp.text_or_null(fs.district, 60), pg_temp.text_or_null(seller.data ->> 'district', 60)),
    COALESCE(pg_temp.text_or_null(fs.city_name, 60), pg_temp.text_or_null(seller.data ->> 'city', 60)),
    pg_temp.digits_or_null(fs.city_ibge_code, 7),
    UPPER(COALESCE(pg_temp.text_or_null(fs.state_code, 2), pg_temp.text_or_null(seller.data ->> 'state', 2))),
    COALESCE(pg_temp.digits_or_null(fs.zip_code, 8), pg_temp.digits_or_null(seller.data ->> 'cep', 8)),
    pg_temp.text_or_null(seller.data ->> 'email', 120),
    COALESCE(pg_temp.digits_or_null(fs.phone, 14), pg_temp.digits_or_null(seller.data ->> 'phone', 14))
FROM (SELECT 1) AS anchor
LEFT JOIN LATERAL (
    SELECT * FROM public.fiscal_settings ORDER BY created_at ASC LIMIT 1
) AS fs ON TRUE
LEFT JOIN LATERAL (
    SELECT sc.config_value::jsonb AS data
    FROM public.system_config sc
    WHERE sc.config_key = 'MELHOR_ENVIO_SELLER'
      AND sc.config_value ~ '^\s*\{'
    LIMIT 1
) AS seller ON TRUE
WHERE NOT EXISTS (SELECT 1 FROM public.company_profile);

-- O remetente do frete passa a ler a empresa: o registro de envio guarda só o que
-- é exclusivo do frete (modelo de envio e chaves de nota/DC-e).
UPDATE public.system_config
SET config_value = (config_value::jsonb
        - ARRAY['name', 'email', 'phone', 'document', 'company_document', 'state_register',
                'cep', 'address', 'number', 'complement', 'district', 'city', 'state'])::text,
    updated_at = now()
WHERE config_key = 'MELHOR_ENVIO_SELLER'
  AND config_value ~ '^\s*\{';
