-- =============================================================================
-- V19__performance_final_indexes.sql
-- Índices finais para garantir performance em auditoria, marketing e fila de envios
-- =============================================================================

-- Índice para busca por status na fila de e-mails (otimiza o reprocessamento)
CREATE INDEX IF NOT EXISTS idx_email_queue_status ON email_queue(status);

-- Índice para busca por usuário nos logs de auditoria (painel admin)
CREATE INDEX IF NOT EXISTS idx_audit_log_performed_by ON audit_logs(performed_by_user_id);

-- Índice para busca por código de cupom (otimiza validação no checkout)
-- Nota: O campo 'code' já pode ter um índice UNIQUE, mas este garante performance em buscas variadas.
CREATE INDEX IF NOT EXISTS idx_coupons_code ON coupons(code);

-- Índice para busca de inscritos ativos na newsletter
CREATE INDEX IF NOT EXISTS idx_newsletter_subscribers_active ON newsletter_subscribers(active);
