-- V53__add_name_email_to_affiliates.sql
-- Adição dos campos name e email à tabela de affiliates para sincronização com a entidade Java

ALTER TABLE affiliates
ADD COLUMN IF NOT EXISTS name VARCHAR(255),
ADD COLUMN IF NOT EXISTS email VARCHAR(255);

COMMENT ON COLUMN affiliates.name IS 'Nome do afiliado para exibição';
COMMENT ON COLUMN affiliates.email IS 'E-mail do afiliado para contato';