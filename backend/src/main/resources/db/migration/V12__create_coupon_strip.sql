-- =============================================================================
-- V12: Faixa de cupom da loja (curadoria do administrador)
--
-- O administrador liga/desliga a faixa de cupom e escolhe QUAL cupom aparece na
-- faixa animada do topo da loja. Tabela dedicada com UMA linha (singleton), no
-- mesmo padrao do modulo de carrinho abandonado (abandoned_cart_configs).
--
-- Decisoes:
--   - Tabela dedicada em vez de coluna em coupons: o toggle e a selecao do
--     cupom precisam ser gravados na mesma transacao (uma unica fonte de verdade).
--   - ON DELETE SET NULL: excluir o cupom limpa a selecao sem quebrar a faixa.
--   - Singleton garantido na aplicacao (findFirst + deleteAll + save).
-- =============================================================================
CREATE TABLE IF NOT EXISTS public.coupon_strip (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    enabled BOOLEAN NOT NULL DEFAULT false,
    coupon_id UUID REFERENCES public.coupons(id) ON DELETE SET NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
