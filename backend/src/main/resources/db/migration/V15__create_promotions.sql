-- =============================================================================
-- V15: Promoções da Home (carrosséis nomeados curados pelo administrador)
--
-- Cada promoção vira um carrossel na Home da loja e uma página pública própria.
-- A ordem da lista no painel é a ordem dos carrosséis na vitrine.
--
-- Decisões:
--   - Tabela dedicada: não toca produtos, destaques nem outdoor.
--   - slug UNIQUE: endereço público estável (/promocao/{slug}); renomear o
--     nome não altera o slug, evitando links quebrados.
--   - promotion_items com UNIQUE (promotion_id, variant_id): a mesma variante
--     não aparece duas vezes no mesmo carrossel.
--   - ON DELETE CASCADE: excluir a promoção remove seus itens; excluir a
--     variante remove apenas o item da promoção.
--   - SEM flag "ativo": promoção vazia ou com variantes inativas é ocultada
--     pela vitrine, mas continua editável no painel.
--   - SEM índice único parcial sobre campo mutável (lição V3/V11/V12/V14).
-- =============================================================================
CREATE TABLE IF NOT EXISTS public.promotions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL,
    slug VARCHAR(140) NOT NULL UNIQUE,
    position INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.promotion_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    promotion_id UUID NOT NULL REFERENCES public.promotions(id) ON DELETE CASCADE,
    variant_id UUID NOT NULL REFERENCES public.product_variants(id) ON DELETE CASCADE,
    position INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_promotion_item_variant UNIQUE (promotion_id, variant_id)
);

CREATE INDEX IF NOT EXISTS idx_promotions_position ON public.promotions (position);
CREATE INDEX IF NOT EXISTS idx_promotion_items_promotion_position
    ON public.promotion_items (promotion_id, position);
