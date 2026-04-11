-- V49__expand_affiliate_fields.sql
-- Adiciona campos bancários e suporte a documentos para gestão individual de criadores

ALTER TABLE affiliates 
ADD COLUMN IF NOT EXISTS bank_code VARCHAR(10),
ADD COLUMN IF NOT EXISTS bank_agency VARCHAR(20),
ADD COLUMN IF NOT EXISTS bank_account VARCHAR(30),
ADD COLUMN IF NOT EXISTS bank_account_type VARCHAR(20),
ADD COLUMN IF NOT EXISTS pix_key VARCHAR(255);

-- Comentários para documentação das colunas
COMMENT ON COLUMN affiliates.bank_code IS 'Código do banco (ex: 001 para BB, 237 para Bradesco)';
COMMENT ON COLUMN affiliates.bank_agency IS 'Número da agência bancária';
COMMENT ON COLUMN affiliates.bank_account IS 'Número da conta com dígito';
COMMENT ON COLUMN affiliates.bank_account_type IS 'Tipo de conta (CHECKING, SAVINGS)';
COMMENT ON COLUMN affiliates.pix_key IS 'Chave PIX principal para pagamentos';
