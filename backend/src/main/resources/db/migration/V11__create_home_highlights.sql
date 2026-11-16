-- =============================================================================
-- V11: Destaques da Home (carrossel "Destaques do Ateliê" da loja)
--
-- O admin escolhe quais VARIANTES de produto aparecem no carrossel da página
-- inicial e em que ordem. Tabela dedicada (em vez de coluna em product_variants)
-- para não tocar o módulo de produtos e manter a ordem explícita.
--
-- Decisões:
--   - UNIQUE (variant_id): chave natural imutável -> aceitavel no banco.
--   - SEM indice unico parcial sobre flag mutavel (quebra swap em flush).
--   - ON DELETE CASCADE: variante excluida remove o destaque.
-- =============================================================================
CREATE TABLE IF NOT EXISTS public.home_highlights (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    variant_id UUID NOT NULL REFERENCES public.product_variants(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_home_highlights_variant UNIQUE (variant_id)
);

CREATE INDEX IF NOT EXISTS idx_home_highlights_position ON public.home_highlights (position);
