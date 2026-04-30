-- Migration final para consolidar estrutura de product_variants
-- Esta migration garante que todas as colunas estejam no estado correto

DO $$
BEGIN
    -- 1. Se 'stock_quantity' existir e 'stock' não, renomeia
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'stock_quantity') 
    AND NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'stock') THEN
        UPDATE product_variants SET stock_quantity = 0 WHERE stock_quantity IS NULL;
        ALTER TABLE product_variants RENAME COLUMN stock_quantity TO stock;
    END IF;
    
    -- 2. Se 'stock' existir e 'stock_quantity' também, remove stock_quantity
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'stock') 
    AND EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'stock_quantity') THEN
        ALTER TABLE product_variants DROP COLUMN stock_quantity;
    END IF;
    
    -- 3. Garante que stock não tem valores nulos
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'stock') THEN
        UPDATE product_variants SET stock = 0 WHERE stock IS NULL;
    END IF;
END $$;
