-- Migração para adicionar suporte a Soft Delete na tabela de produtos
ALTER TABLE products ADD COLUMN IF NOT EXISTS deleted BOOLEAN DEFAULT FALSE;

-- Atualizar registros existentes para garantir que não sejam nulos
UPDATE products SET deleted = FALSE WHERE deleted IS NULL;

-- Tornar a coluna NOT NULL e adicionar índice para performance
ALTER TABLE products ALTER COLUMN deleted SET NOT NULL;
CREATE INDEX IF NOT EXISTS idx_products_deleted ON products(deleted);
