-- V27__migrate_attributes_to_fixed_columns.sql
-- Migrar dados de attributes_json para colunas color e size e remover o JSON

-- 1. Adicionar colunas se não existirem
ALTER TABLE product_variants ADD COLUMN IF NOT EXISTS color VARCHAR(50);
ALTER TABLE product_variants ADD COLUMN IF NOT EXISTS size VARCHAR(50);

-- 2. Migrar dados existentes do JSONB para as colunas fixas
-- Assume-se que as chaves no JSON são 'cor' e 'tamanho' ou 'color' e 'size'
UPDATE product_variants
SET 
    color = COALESCE(color, attributes_json->>'cor', attributes_json->>'color'),
    size = COALESCE(size, attributes_json->>'tamanho', attributes_json->>'size')
WHERE attributes_json IS NOT NULL;

-- 3. Remover a coluna attributes_json
ALTER TABLE product_variants DROP COLUMN IF EXISTS attributes_json;
