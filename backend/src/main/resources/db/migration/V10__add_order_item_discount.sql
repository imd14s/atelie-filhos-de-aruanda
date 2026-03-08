-- V10: Adiciona coluna discount na tabela order_items para resolver erro 500 no checkout
ALTER TABLE order_items ADD COLUMN IF NOT EXISTS discount DECIMAL(19, 2) DEFAULT 0.00;
