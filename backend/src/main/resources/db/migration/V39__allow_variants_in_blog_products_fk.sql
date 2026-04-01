-- Migration: V39__allow_variants_in_blog_products_fk.sql
-- Description: Remove a Foreign Key restritiva de product_id para permitir IDs de variantes.

-- 1. Remover a constraint de Foreign Key que aponta apenas para a tabela 'products'
ALTER TABLE blog_post_products DROP CONSTRAINT IF EXISTS blog_post_products_product_id_fkey;

-- Nota: Mantemos o campo como UUID e a restrição UNIQUE(post_id, product_id).
-- A integridade agora é garantida pela camada de aplicação que valida se o ID pertence a um produto ou variante existente.
