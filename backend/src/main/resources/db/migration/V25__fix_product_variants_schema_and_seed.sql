-- Migração para corrigir colunas faltantes de dimensões nas variantes e adicionar provedor base
ALTER TABLE product_variants ADD COLUMN IF NOT EXISTS weight DECIMAL(10, 3);
ALTER TABLE product_variants ADD COLUMN IF NOT EXISTS height DECIMAL(10, 2);
ALTER TABLE product_variants ADD COLUMN IF NOT EXISTS width DECIMAL(10, 2);
ALTER TABLE product_variants ADD COLUMN IF NOT EXISTS length DECIMAL(10, 2);

-- Garantir existência do provedor LOJA_VIRTUAL para marketplace
INSERT INTO service_providers (id, service_type, code, name, enabled, priority, driver_key, health_enabled, created_at, updated_at)
VALUES (gen_random_uuid(), 'MARKETPLACE', 'LOJA_VIRTUAL', 'Loja Virtual (Interno)', true, 0, 'marketplace.internal', false, NOW(), NOW())
ON CONFLICT (service_type, code) DO NOTHING;
