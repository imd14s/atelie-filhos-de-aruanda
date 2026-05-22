-- V72__drop_legacy_payment_providers_table.sql
-- Remove a tabela legada `payment_providers` junto com todo o ecossistema
-- de código zumbi associado (PaymentProviderEntity, PaymentSettingsController,
-- PaymentProvider domain, InstallmentConfig, PaymentConfig, etc.).
--
-- Histórico da deprecação:
--   * V1 criou a tabela com colunas {id, name, enabled, config (JSONB), ...}.
--   * V35 dropou a coluna `installments` (adicionada em outro momento).
--   * V45 dropou a coluna `config` (chaves API foram para variáveis de ambiente).
--   * Restou apenas {id, name, enabled, created_at, updated_at}.
--
-- O dashboard há tempos migrou de /api/settings/payment para /api/admin/providers,
-- que usa a tabela `service_provider_configs` (com config_json JSONB consolidado).
-- O caminho legado ficou sem consumidor no frontend. Esta migration finaliza
-- a deprecação removendo o resíduo do BD.
--
-- Renumerada de V71 → V72 para resolver conflito Flyway com
-- V71__drop_blog_categories_name_column.sql (criada em paralelo).

DROP TABLE IF EXISTS payment_providers CASCADE;
