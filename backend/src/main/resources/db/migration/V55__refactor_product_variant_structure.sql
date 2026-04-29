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

-- variant_name -> title
ALTER TABLE product_variants RENAME COLUMN variant_name TO title;

-- variant_description -> description
ALTER TABLE product_variants RENAME COLUMN variant_description TO description;

-- stock_quantity -> stock
ALTER TABLE product_variants RENAME COLUMN stock_quantity TO stock;

-- variant_color -> color
ALTER TABLE product_variants RENAME COLUMN variant_color TO color;

-- variant_size -> size
ALTER TABLE product_variants RENAME COLUMN variant_size TO size;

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
