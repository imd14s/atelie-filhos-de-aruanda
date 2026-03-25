-- Expansão de limites para evitar erros de "Value too long" (VARCHAR 50) em campos críticos

-- 1. Analytics (Onde User-Agents longos estouram o limite)
ALTER TABLE analytics_events ALTER COLUMN browser TYPE VARCHAR(512);
ALTER TABLE analytics_events ALTER COLUMN device_type TYPE VARCHAR(255);
ALTER TABLE analytics_events ALTER COLUMN event_type TYPE VARCHAR(100);

-- 2. Pedidos (Para suportar nomes de provedores/fontes mais longos e formatos de telefone variados)
ALTER TABLE orders ALTER COLUMN source TYPE VARCHAR(255);
ALTER TABLE orders ALTER COLUMN customer_phone TYPE VARCHAR(50);
ALTER TABLE orders ALTER COLUMN status TYPE VARCHAR(100);

-- 3. Produtos e Media (Prevenção para status e tipos mais longos no futuro)
ALTER TABLE products ALTER COLUMN status TYPE VARCHAR(100);
ALTER TABLE products ALTER COLUMN source TYPE VARCHAR(100);
ALTER TABLE product_media ALTER COLUMN type TYPE VARCHAR(100);
ALTER TABLE review_media ALTER COLUMN type TYPE VARCHAR(100);
ALTER TABLE inventory_movements ALTER COLUMN type TYPE VARCHAR(100);
