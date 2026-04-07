-- =============================================================================
-- V45__remove_legacy_and_keys.sql
-- Remove tabelas/colunas legadas e move chaves para variáveis de ambiente
-- =============================================================================

-- 1. Remover marketplace_integrations completa
DROP TABLE IF EXISTS product_integrations;
DROP TABLE IF EXISTS marketplace_integrations;

-- 2. Limpar payment_providers
ALTER TABLE payment_providers DROP COLUMN IF EXISTS config;

-- 3. Limpar service_provider_configs
ALTER TABLE service_provider_configs DROP COLUMN IF EXISTS secrets_ref;

-- 4. Remover api_key de configuracoes_ia
ALTER TABLE configuracoes_ia DROP COLUMN IF EXISTS api_key;

-- 5. Remover api_key de fiscal_integrations  
ALTER TABLE fiscal_integrations DROP COLUMN IF EXISTS api_key;

-- 6. Remover mail_password de email_configs
ALTER TABLE email_configs DROP COLUMN IF EXISTS mail_password;