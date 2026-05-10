-- Expansão de limites para evitar erros de "Value too long" (VARCHAR 50) em campos críticos

-- 1. Analytics (Onde User-Agents longos estouram o limite)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'analytics_events' AND column_name = 'browser') THEN
        ALTER TABLE analytics_events ALTER COLUMN browser TYPE VARCHAR(512);
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'analytics_events' AND column_name = 'device_type') THEN
        ALTER TABLE analytics_events ALTER COLUMN device_type TYPE VARCHAR(255);
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'analytics_events' AND column_name = 'event_type') THEN
        ALTER TABLE analytics_events ALTER COLUMN event_type TYPE VARCHAR(100);
    END IF;
END $$;

-- 2. Pedidos (Para suportar nomes de provedores/fontes mais longos e formatos de telefone variados)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'orders' AND column_name = 'source') THEN
        ALTER TABLE orders ALTER COLUMN source TYPE VARCHAR(255);
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'orders' AND column_name = 'customer_phone') THEN
        ALTER TABLE orders ALTER COLUMN customer_phone TYPE VARCHAR(50);
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'orders' AND column_name = 'status') THEN
        ALTER TABLE orders ALTER COLUMN status TYPE VARCHAR(100);
    END IF;
END $$;

-- 3. Produtos e Media (Prevenção para status e tipos mais longos no futuro)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'products' AND column_name = 'status') THEN
        ALTER TABLE products ALTER COLUMN status TYPE VARCHAR(100);
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'products' AND column_name = 'source') THEN
        ALTER TABLE products ALTER COLUMN source TYPE VARCHAR(100);
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_media' AND column_name = 'type') THEN
        ALTER TABLE product_media ALTER COLUMN type TYPE VARCHAR(100);
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'review_media' AND column_name = 'type') THEN
        ALTER TABLE review_media ALTER COLUMN type TYPE VARCHAR(100);
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'inventory_movements' AND column_name = 'type') THEN
        ALTER TABLE inventory_movements ALTER COLUMN type TYPE VARCHAR(100);
    END IF;
END $$;