-- =============================================================================
-- V23 - Remove de fiscal_settings os dados da empresa, agora em company_profile
-- (V22 já copiou os valores). A NF-e passa a ler o emitente do cadastro único.
-- =============================================================================

ALTER TABLE public.fiscal_settings
    DROP COLUMN IF EXISTS legal_name,
    DROP COLUMN IF EXISTS trade_name,
    DROP COLUMN IF EXISTS company_document,
    DROP COLUMN IF EXISTS state_registration,
    DROP COLUMN IF EXISTS street,
    DROP COLUMN IF EXISTS street_number,
    DROP COLUMN IF EXISTS complement,
    DROP COLUMN IF EXISTS district,
    DROP COLUMN IF EXISTS city_name,
    DROP COLUMN IF EXISTS city_ibge_code,
    DROP COLUMN IF EXISTS state_code,
    DROP COLUMN IF EXISTS zip_code,
    DROP COLUMN IF EXISTS phone;
