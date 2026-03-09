-- V15__add_order_document_and_installments.sql
-- Adiciona campos para CPF/CNPJ e número de parcelas nos pedidos

ALTER TABLE orders ADD COLUMN customer_document VARCHAR(20);
ALTER TABLE orders ADD COLUMN installments INTEGER DEFAULT 1;
