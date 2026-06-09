-- =============================================================================
-- V2__backfill_category_slugs.sql
--
-- Backfill de slug para categorias legadas com slug nulo/vazio.
--
-- Contexto: a coluna categories.slug é nullable e categorias criadas antes da
-- introdução do slug (ou semeadas) ficaram sem slug. O backend só gera slug via
-- SlugUtil no fluxo de criação/edição, então linhas antigas nunca foram
-- preenchidas. As URLs públicas da loja são montadas com slug (nunca id); um
-- slug nulo produzia `?categoria=null` e quebrava a seleção de categoria.
--
-- Esta migration replica a regra do SlugUtil.slugify em SQL:
--   remove acentos (unaccent) -> minúsculas -> troca não-alfanumérico por hífen
--   -> remove hifens das bordas. Em caso de slugs duplicados entre as linhas
--   preenchidas, adiciona sufixo numérico para respeitar categories_slug_key.
-- Idempotente: só toca linhas com slug IS NULL OR slug = '' (no-op se já houver
-- backfill manual aplicado).
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS unaccent;

WITH slugified AS (
    SELECT
        id,
        NULLIF(
            regexp_replace(
                regexp_replace(lower(unaccent(name)), '[^a-z0-9]+', '-', 'g'),
                '(^-+)|(-+$)', '', 'g'
            ),
            ''
        ) AS base_slug
    FROM public.categories
    WHERE slug IS NULL OR slug = ''
),
numbered AS (
    SELECT
        id,
        -- fallback para o id quando o nome não gera slug (ex.: só símbolos),
        -- garantindo unicidade e evitando slug vazio/nulo persistente.
        COALESCE(base_slug, 'categoria-' || id::text) AS base_slug,
        row_number() OVER (
            PARTITION BY COALESCE(base_slug, 'categoria-' || id::text)
            ORDER BY id
        ) AS occurrence
    FROM slugified
)
UPDATE public.categories AS category
SET
    slug = CASE
        WHEN numbered.occurrence = 1 THEN numbered.base_slug
        ELSE numbered.base_slug || '-' || numbered.occurrence
    END,
    updated_at = now()
FROM numbered
WHERE category.id = numbered.id;
