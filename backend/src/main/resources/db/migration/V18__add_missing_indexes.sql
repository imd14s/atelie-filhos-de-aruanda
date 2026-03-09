-- =============================================================================
-- V18__add_missing_indexes.sql
-- Índices para otimizar filtros de estado e buscas por chaves únicas (slug)
-- =============================================================================

-- Índice para busca rápida por slug em produtos
CREATE INDEX IF NOT EXISTS idx_products_slug ON products(slug);

-- Índice para filtro de produtos ativos (usado em quase todas as listagens do cliente)
CREATE INDEX IF NOT EXISTS idx_products_active ON products(active);

-- Índice para chaves estrangeiras de usuários em pedidos (otimiza joins e filtros por cliente)
CREATE INDEX IF NOT EXISTS idx_orders_user_id ON orders(user_id);

-- Índice para filtro de categorias ativas
CREATE INDEX IF NOT EXISTS idx_categories_active ON categories(active);
