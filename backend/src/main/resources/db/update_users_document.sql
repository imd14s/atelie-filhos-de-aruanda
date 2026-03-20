-- Script Auxiliar de Atualização (Manual)
-- Adiciona colunas de documento à tabela users se elas ainda não existirem.
-- Isso evita conflitos com o V1 consolidado em ambientes que já rodaram o Flyway.

ALTER TABLE users ADD COLUMN IF NOT EXISTS document VARCHAR(20);
ALTER TABLE users ADD COLUMN IF NOT EXISTS document_type VARCHAR(20);

-- Remoção de colunas legadas (V35 consolidado)
ALTER TABLE payment_providers DROP COLUMN IF EXISTS installments;
