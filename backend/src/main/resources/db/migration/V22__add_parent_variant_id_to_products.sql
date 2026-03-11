-- Migração para adicionar campo parent_variant_id aos produtos
ALTER TABLE products ADD COLUMN parent_variant_id UUID;

-- Índices para melhorar a performance de busca por variante pai
CREATE INDEX idx_products_parent_variant_id ON products(parent_variant_id);
