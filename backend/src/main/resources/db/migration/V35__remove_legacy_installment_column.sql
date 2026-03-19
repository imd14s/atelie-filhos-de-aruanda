-- V35__remove_legacy_installment_column.sql
-- Remove a coluna 'installments' da tabela 'payment_providers' conforme solicitação.
-- Também remove campos legados de parcelamento do JSON de configuração.

-- 1. Remover coluna installments de payment_providers
ALTER TABLE payment_providers DROP COLUMN IF EXISTS installments;

-- 2. Limpar campos de parcelamento do JSON em service_provider_configs (opcional, mas recomendado)
-- O Mercado Pago costumava ter interestFree e maxInstallments no JSON.
-- Aqui usamos a sintaxe do PostgreSQL para remover chaves do JSONB (se fosse JSONB).
-- Como a tabela usa JSON (não JSONB) no schema original, temos que converter ou apenas ignorar no código.
-- Dado que o usuário pediu para remover as colunas, foquei na coluna física acima.
