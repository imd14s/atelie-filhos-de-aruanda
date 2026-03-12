-- V26__restructure_products_variants_and_media.sql
-- Reestruturação de Produtos, Variantes e Mídias

-- 1. ADICIONAR CAMPOS NAS VARIANTES
ALTER TABLE product_variants ADD COLUMN IF NOT EXISTS is_main BOOLEAN DEFAULT FALSE;

-- 2. CRIAR TABELA DE MÍDIAS CENTRALIZADA
CREATE TABLE IF NOT EXISTS product_media (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id UUID NOT NULL REFERENCES products(id) ON DELETE CASCADE,
    variant_id UUID REFERENCES product_variants(id) ON DELETE CASCADE,
    url VARCHAR(512) NOT NULL,
    type VARCHAR(20) NOT NULL DEFAULT 'IMAGE', -- IMAGE, VIDEO
    is_cover BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order INTEGER DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW()
);

-- 3. GARANTIR UNICIDADE DE VARIANTE PRINCIPAL E CAPA POR PRODUTO
CREATE UNIQUE INDEX idx_product_variant_main ON product_variants (product_id) WHERE (is_main = true);
CREATE UNIQUE INDEX idx_product_media_cover ON product_media (product_id) WHERE (is_cover = true);

-- 4. MIGRAÇÃO DE DADOS: MARCAR UMA VARIANTE COMO PRINCIPAL PARA CADA PRODUTO
-- Se o produto já tem variantes, marca a primeira (menor ID) como principal
UPDATE product_variants 
SET is_main = true 
WHERE id IN (
    SELECT DISTINCT ON (product_id) id 
    FROM product_variants 
    ORDER BY product_id, created_at ASC
);

-- Para produtos que NÃO possuem variantes, criar uma variante principal baseada nos dados do produto
INSERT INTO product_variants (id, product_id, sku, name, description, price, original_price, stock_quantity, weight, height, width, length, active, is_main, created_at, updated_at)
SELECT 
    gen_random_uuid(), 
    p.id, 
    'SKU-' || p.slug, 
    p.name, 
    p.description, 
    p.price, 
    p.original_price, 
    0, 
    COALESCE(p.weight, 0), 
    COALESCE(p.height, 0), 
    COALESCE(p.width, 0), 
    COALESCE(p.length, 0), 
    p.active, 
    true, 
    p.created_at, 
    p.updated_at
FROM products p
WHERE NOT EXISTS (SELECT 1 FROM product_variants pv WHERE pv.product_id = p.id);

-- 5. MIGRAÇÃO DE DADOS: MOVER INFORMAÇÕES DE PRODUTO PARA A VARIANTE PRINCIPAL (se campos estiverem vazios)
UPDATE product_variants pv
SET 
    name = p.name,
    description = p.description,
    weight = COALESCE(pv.weight, p.weight),
    height = COALESCE(pv.height, p.height),
    width = COALESCE(pv.width, p.width),
    length = COALESCE(pv.length, p.length)
FROM products p
WHERE pv.product_id = p.id AND pv.is_main = true AND (pv.name IS NULL OR pv.name = '');

-- 6. MIGRAÇÃO DE MÍDIAS: COPIAR IMAGENS PARA A NOVA TABELA
-- De product_images
INSERT INTO product_media (product_id, url, type, is_cover)
SELECT product_id, image_url, 'IMAGE', FALSE
FROM product_images;

-- De product_variants (imagens específicas das variantes)
INSERT INTO product_media (product_id, variant_id, url, type, is_cover)
SELECT product_id, id, image_url, 'IMAGE', FALSE
FROM product_variants
WHERE image_url IS NOT NULL AND image_url <> '';

-- Marcar a imagem do produto como CAPA
INSERT INTO product_media (product_id, url, type, is_cover)
SELECT id, image_url, 'IMAGE', TRUE
FROM products
WHERE image_url IS NOT NULL AND image_url <> ''
ON CONFLICT DO NOTHING;

-- 7. REMOVER COLUNAS REDUNDANTES (APÓS GARANTIR QUE CÓDIGO ESTÁ ATUALIZADO)
-- Nota: Em ambiente de dev, podemos remover agora. Em prod, seria melhor manter as colunas como depreciadas.
-- Vamos remover para seguir o que o usuário pediu ("os demais projetos ... serão refatorados").
ALTER TABLE products DROP COLUMN IF EXISTS name;
ALTER TABLE products DROP COLUMN IF EXISTS description;
ALTER TABLE products DROP COLUMN IF EXISTS price;
ALTER TABLE products DROP COLUMN IF EXISTS original_price;
ALTER TABLE products DROP COLUMN IF EXISTS image_url;
ALTER TABLE products DROP COLUMN IF EXISTS weight;
ALTER TABLE products DROP COLUMN IF EXISTS height;
ALTER TABLE products DROP COLUMN IF EXISTS width;
ALTER TABLE products DROP COLUMN IF EXISTS length;

-- Limpar tabelas de imagens legadas
DROP TABLE IF EXISTS product_images;
DROP TABLE IF EXISTS product_variant_images;
