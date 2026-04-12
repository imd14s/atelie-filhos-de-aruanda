-- V49__expand_creator_fields.sql
-- Adição de campos bancários e PIX à tabela de Creators para automatização de pagamentos

ALTER TABLE creators 
ADD COLUMN IF NOT EXISTS bank_code VARCHAR(10),
ADD COLUMN IF NOT EXISTS bank_agency VARCHAR(20),
ADD COLUMN IF NOT EXISTS bank_account VARCHAR(30),
ADD COLUMN IF NOT EXISTS bank_account_type VARCHAR(20),
ADD COLUMN IF NOT EXISTS pix_key VARCHAR(255);

-- Comentários para documentação do schema
COMMENT ON COLUMN creators.bank_code IS 'Código do banco (ex: 001 para BB, 237 para Bradesco)';
COMMENT ON COLUMN creators.bank_agency IS 'Número da agência bancária';
COMMENT ON COLUMN creators.bank_account IS 'Número da conta com dígito';
COMMENT ON COLUMN creators.bank_account_type IS 'Tipo de conta (CHECKING, SAVINGS)';
COMMENT ON COLUMN creators.pix_key IS 'Chave PIX principal para pagamentos';
