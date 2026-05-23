-- V63__cleanup_product_variants_gtin_ghost_column.sql
-- Em dev com ddl-auto=update, o Hibernate criou silenciosamente uma
-- coluna fantasma `product_gtin` em product_variants porque a entidade
-- ProductVariantEntity mapeava @Column(name = "product_gtin"), enquanto
-- a coluna real é `gtin` (V1).
--
-- A entidade foi corrigida para @Column(name = "gtin"). Esta migration
-- recupera dados eventualmente gravados na coluna fantasma e a remove.

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'product_variants' AND column_name = 'product_gtin'
    ) THEN
        UPDATE product_variants
        SET gtin = COALESCE(gtin, product_gtin)
        WHERE gtin IS NULL AND product_gtin IS NOT NULL;

        ALTER TABLE product_variants DROP COLUMN product_gtin;
    END IF;
END $$;
