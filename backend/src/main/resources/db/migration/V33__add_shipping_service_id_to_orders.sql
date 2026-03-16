-- V33__add_shipping_service_id_to_orders.sql
-- Adiciona a coluna shipping_service_id na tabela orders para sincronizar com a OrderEntity
ALTER TABLE orders ADD COLUMN IF NOT EXISTS shipping_service_id VARCHAR(255);
