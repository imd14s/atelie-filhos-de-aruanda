-- Adicionar campo cellphone na tabela users
ALTER TABLE users ADD COLUMN IF NOT EXISTS cellphone VARCHAR(20);
