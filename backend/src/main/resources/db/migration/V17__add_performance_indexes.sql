-- =============================================================================
-- V17__add_performance_indexes.sql
-- Índices vitais para resolver problemas N+1 e varredura completa nas buscas
-- =============================================================================

-- Índice para busca de itens por pedido (Caso clássico de N+1 no JpaOrderRepository)
CREATE INDEX IF NOT EXISTS idx_order_items_order_id ON order_items(order_id);

-- Índice para busca de itens por produto (Relatórios e estatísticas)
CREATE INDEX IF NOT EXISTS idx_order_items_product_id ON order_items(product_id);

-- Índice para busca de logs de auditoria por data (Cleanup jobs e Dashboard)
CREATE INDEX IF NOT EXISTS idx_audit_log_created_at ON audit_log(created_at);

-- Índice para busca de mensagens de clientes por e-mail (CRM)
CREATE INDEX IF NOT EXISTS idx_customer_messages_email ON customer_messages(customer_email);

-- Índice para cupons ativos e datas de validade
CREATE INDEX IF NOT EXISTS idx_coupons_active_dates ON coupons(active, start_date, end_date);
