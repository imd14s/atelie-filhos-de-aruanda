-- =============================================================================
-- V20__performance_cart_indexes.sql
-- Índices para otimizar operações no carrinho e busca de variantes
-- =============================================================================

-- Índices para acelerar carregamento de itens do carrinho (Evita Seq Scan em CartItemEntity)
CREATE INDEX IF NOT EXISTS idx_cart_items_cart_id ON cart_items(cart_id);
CREATE INDEX IF NOT EXISTS idx_cart_items_product_id ON cart_items(product_id);
CREATE INDEX IF NOT EXISTS idx_cart_items_variant_id ON cart_items(variant_id);

-- Índice para busca rápida de variantes por SKU (Validação de estoque e integração)
-- Nota: Unique constraint já cria o índice, mas este garante se for apenas UNIQUE e não INDEX
CREATE INDEX IF NOT EXISTS idx_product_variants_sku ON product_variants(sku);
