-- =============================================================================
-- V17__add_performance_indexes.sql
-- Índices vitais para resolver problemas N+1 e varredura completa nas buscas
-- =============================================================================

-- Índice GIN para otimização de consultas textuais (Full Text Search) na tabela de produtos
-- Isso impede o banco de rodar um table scan completo quando os usuários pesquisarem por produtos
CREATE INDEX IF NOT EXISTS idx_products_search_gin 
ON products USING GIN (to_tsvector('portuguese', name || ' ' || COALESCE(description, '')));

-- Índice composto para otimizar métricas do Dashboard (agrupamentos por Data de Criação e Status)
CREATE INDEX IF NOT EXISTS idx_orders_created_status 
ON orders(created_at, status);

-- Índice composto para relacionar intensivos do Analytics (Quantos pedidos contém X produto)
CREATE INDEX IF NOT EXISTS idx_order_items_order_product 
ON order_items(order_id, product_id);
