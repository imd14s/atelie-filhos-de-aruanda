-- =============================================================================
-- V46__add_encrypted_document.sql
-- Adiciona coluna criptografada para documento de usuários
-- =============================================================================

-- Adicionar coluna criptografada para documento
ALTER TABLE users ADD COLUMN IF NOT EXISTS document_encrypted TEXT;

-- Adicionar coluna criptografada para documento de pedidos
ALTER TABLE orders ADD COLUMN IF NOT EXISTS customer_document_encrypted TEXT;