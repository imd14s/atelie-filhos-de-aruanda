-- =============================================================================
-- V13: Guest checkout — vínculo de pedidos e usos de cupom por e-mail
--
-- Um visitante pode comprar sem criar conta. O pedido fica com user_id NULL e
-- é identificado pelo e-mail informado no checkout. Duas necessidades:
--
--   1. LIMITE POR USUÁRIO DE CUPOM PARA VISITANTE: hoje coupon_usages só aceita
--      user_id (NOT NULL), então o uso de guest não é registrado e o limite
--      "1x por usuário" não se aplica. Passamos a registrar o uso pelo e-mail
--      (customer_email), mantendo user_id para quem tem conta.
--
--   2. RESGATE DE HISTÓRICO AO CRIAR CONTA: ao confirmar uma conta nova, os
--      pedidos antigos (user_id NULL) do mesmo e-mail são vinculados à conta.
--      O índice parcial em orders acelera essa busca sem afetar o resto.
--
-- Decisoes:
--   - SEM unicidade nova: o mesmo e-mail pode ter quantas compras quiser
--     (comportamento de qualquer e-commerce). Índice único parcial sobre dado
--     mutável é anti-padrão (lição MEMORIA: idx_product_media_cover).
--   - coupon_usages.user_id vira NULLABLE: uso de guest grava só o e-mail;
--     backfill de conta completa o user_id depois.
--   - Índice composto (coupon_id, customer_email) serve a contagem do limite.
-- =============================================================================
ALTER TABLE public.coupon_usages ALTER COLUMN user_id DROP NOT NULL;

ALTER TABLE public.coupon_usages ADD COLUMN customer_email varchar(255);

CREATE INDEX IF NOT EXISTS idx_coupon_usages_coupon_email
    ON public.coupon_usages (coupon_id, customer_email);

CREATE INDEX IF NOT EXISTS idx_orders_guest_email
    ON public.orders (customer_email) WHERE user_id IS NULL;
