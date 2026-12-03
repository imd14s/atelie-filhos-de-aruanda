-- =============================================================================
-- V14: Outdoor da loja (banners promocionais acima do hero da Home)
--
-- O administrador cadastra quantos banners quiser, com arte para desktop e
-- mobile e um destino de clique: uma variante do catalogo ou uma URL livre
-- (pagina do blog, area do site ou link externo).
--
-- Decisoes:
--   - Tabela dedicada: nao toca produtos, cupons nem configuracoes singleton.
--   - SEM flag "ativo": banner salvo e exibido; excluir remove da vitrine.
--   - SEM limite de quantidade: a ordem explicita e guardada em position.
--   - variant_id ON DELETE SET NULL: banner com variante removida e ignorado
--     pela vitrine, mas continua visivel no painel para o admin corrigir.
--   - SEM indice unico parcial sobre flag mutavel (lição V3/V11/V12).
-- =============================================================================
CREATE TABLE IF NOT EXISTS public.outdoor_banners (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title VARCHAR(255) NOT NULL,
    alt_text VARCHAR(255),
    image_desktop_url VARCHAR(512) NOT NULL,
    image_mobile_url VARCHAR(512) NOT NULL,
    link_type VARCHAR(20) NOT NULL,
    variant_id UUID REFERENCES public.product_variants(id) ON DELETE SET NULL,
    custom_url VARCHAR(2048),
    position INTEGER NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_outdoor_banners_position ON public.outdoor_banners (position);
