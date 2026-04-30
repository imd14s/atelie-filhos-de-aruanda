-- Refatoração da estrutura de produtos e variantes
-- Move campos de 'products' para 'product_variants'
-- Simplifica nomenclatura de colunas

-- =============================================================================
-- ETAPA 1: Adicionar colunas novas em product_variants
-- =============================================================================

-- Adicionar slug (movido de products)
ALTER TABLE product_variants ADD COLUMN IF NOT EXISTS slug VARCHAR(255);

-- Adicionar last_notified_price (movido de products)
ALTER TABLE product_variants ADD COLUMN IF NOT EXISTS last_notified_price DECIMAL(19,2);

-- =============================================================================
-- ETAPA 2: Renomear colunas existentes (simplificar nomenclatura)
-- =============================================================================

-- variant_name -> title (apenas se a coluna variant_name existir e title não)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'variant_name') 
    AND NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'title') THEN
        ALTER TABLE product_variants RENAME COLUMN variant_name TO title;
    END IF;
END $$;

-- variant_description -> description (apenas se variant_description existir e description não)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'variant_description') 
    AND NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'description') THEN
        ALTER TABLE product_variants RENAME COLUMN variant_description TO description;
    END IF;
END $$;

-- stock_quantity -> stock (apenas se stock_quantity existir e stock não)
-- Primeiro, preenche valores nulos com 0
UPDATE product_variants SET stock_quantity = 0 WHERE stock_quantity IS NULL AND EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'stock_quantity');

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'stock_quantity') 
    AND NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'stock') THEN
        ALTER TABLE product_variants RENAME COLUMN stock_quantity TO stock;
    END IF;
END $$;

-- variant_color -> color (apenas se variant_color existir e color não)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'variant_color') 
    AND NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'color') THEN
        ALTER TABLE product_variants RENAME COLUMN variant_color TO color;
    END IF;
END $$;

-- variant_size -> size (apenas se variant_size existir e size não)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'variant_size') 
    AND NOT EXISTS (SELECT 1 FROM information_schema.columns WHERE table_name = 'product_variants' AND column_name = 'size') THEN
        ALTER TABLE product_variants RENAME COLUMN variant_size TO size;
    END IF;
END $$;

-- =============================================================================
-- ETAPA 3: Remover colunas de 'products' (tudo está em product_variants)
-- =============================================================================

-- Remover campos que foram movidos para variantes ou são redundantes
ALTER TABLE products DROP COLUMN IF EXISTS name;
ALTER TABLE products DROP COLUMN IF EXISTS description;
ALTER TABLE products DROP COLUMN IF EXISTS price;
ALTER TABLE products DROP COLUMN IF EXISTS weight;
ALTER TABLE products DROP COLUMN IF EXISTS height;
ALTER TABLE products DROP COLUMN IF EXISTS width;
ALTER TABLE products DROP COLUMN IF EXISTS length;
ALTER TABLE products DROP COLUMN IF EXISTS last_notified_price;
ALTER TABLE products DROP COLUMN IF EXISTS slug;

-- Nota: O campo 'stock' em products é uma @Formula (calculado), não coluna real
-- Portanto, não precisa ser removido da tabela
