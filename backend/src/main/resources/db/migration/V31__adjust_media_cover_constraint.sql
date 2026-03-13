-- V31__adjust_media_cover_constraint.sql
-- Ajuste de constraints para permitir uma capa por variante e uma variante principal por produto

-- 1. Remover a constraint de cobertura única por PRODUTO completo
DROP INDEX IF EXISTS idx_product_media_cover;

-- 2. Criar nova constraint para garantir apenas UMA capa por VARIANTE
-- Usamos uma constraint única que considera o variant_id. 
-- Como variant_id pode ser nulo (mídias globais do produto), precisamos de duas constraints ou um índice condicional.

-- Índice para variantes: Apenas uma capa por variant_id
CREATE UNIQUE INDEX idx_variant_media_cover ON product_media (variant_id) WHERE (is_cover = true AND variant_id IS NOT NULL);

-- Índice para mídias globais: Apenas uma capa por product_id onde variant_id é nulo
CREATE UNIQUE INDEX idx_product_global_media_cover ON product_media (product_id) WHERE (is_cover = true AND variant_id IS NULL);

-- 3. Reforçar a constraint de variante principal (caso não exista ou precise ser recriada)
DROP INDEX IF EXISTS idx_product_variant_main;
CREATE UNIQUE INDEX idx_product_variant_main ON product_variants (product_id) WHERE (is_main = true);
