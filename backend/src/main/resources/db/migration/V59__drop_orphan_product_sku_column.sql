-- Remove a coluna órfã `product_sku` em `product_variants`.
--
-- Contexto: a coluna real do SKU na tabela `product_variants` é `sku`
-- (criada em V1__init_schema.sql com NOT NULL UNIQUE). A entidade
-- ProductVariantEntity, porém, mapeava o campo `sku` para uma coluna
-- chamada `product_sku`. Em ambientes com `ddl-auto: update` (dev),
-- isso fez o Hibernate criar uma segunda coluna `product_sku` na tabela,
-- enquanto a coluna `sku` original (NOT NULL) ficava sem receber valores
-- e provocava violação de integridade ao inserir novas variantes.
--
-- Esta migração:
--   1. Copia o valor de `product_sku` para `sku` quando `sku` estiver nulo
--      (preserva dados criados antes da correção da entidade).
--   2. Remove a coluna fantasma `product_sku`.
-- É idempotente: só executa se a coluna existir.

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_name = 'product_variants'
          AND column_name = 'product_sku'
    ) THEN
        UPDATE product_variants
        SET sku = product_sku
        WHERE sku IS NULL AND product_sku IS NOT NULL;

        ALTER TABLE product_variants DROP COLUMN product_sku;
    END IF;
END $$;
