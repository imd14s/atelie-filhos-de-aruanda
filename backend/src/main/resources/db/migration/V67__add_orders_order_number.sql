-- V67__add_orders_order_number.sql
-- A entidade OrderEntity mapeia order_number e a feature é central:
-- OrderService:128 gera automaticamente, JpaOrderRepository:42 oferece
-- findByOrderNumberAndSource, e o campo flui de CreateOrderRequest até
-- OrderResponse. Mas a coluna nunca foi criada via migration (Hibernate
-- com ddl-auto=update a criou silenciosamente em dev).

ALTER TABLE orders ADD COLUMN IF NOT EXISTS order_number VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_orders_order_number ON orders(order_number);
