-- =============================================================================
-- V24 - Custo dos produtos e lucro real por venda
-- -----------------------------------------------------------------------------
-- O lucro deixa de ser "VGV x margem informada". Cada variante do catálogo
-- ganha um custo (produção pela ficha ou compra para revenda), guardado em
-- histórico, e cada venda manual passa a guardar custo, forma de pagamento,
-- taxas congeladas, custos variáveis, lucro real e margem realizada.
-- O preço dos produtos e a loja não são alterados.
-- =============================================================================

-- Histórico de custo por variante: cada mudança é uma nova linha.
CREATE TABLE IF NOT EXISTS public.product_costs (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    variant_id    UUID NOT NULL REFERENCES public.product_variants(id) ON DELETE CASCADE,
    cost_type     VARCHAR(20) NOT NULL CHECK (cost_type IN ('PRODUCTION', 'RESALE')),
    recipe_id     UUID REFERENCES public.pricing_recipes(id) ON DELETE SET NULL,
    purchase_cost NUMERIC(12, 2) CHECK (purchase_cost >= 0),
    unit_cost     NUMERIC(12, 2) NOT NULL CHECK (unit_cost >= 0),
    valid_from    TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by    VARCHAR(64),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_product_costs_variant_valid
    ON public.product_costs (variant_id, valid_from DESC);
CREATE INDEX IF NOT EXISTS idx_product_costs_recipe ON public.product_costs (recipe_id);

-- Venda manual: lucro real.
ALTER TABLE public.manual_sales
    ADD COLUMN IF NOT EXISTS unit_cost           NUMERIC(12, 2) CHECK (unit_cost >= 0),
    ADD COLUMN IF NOT EXISTS payment_method      VARCHAR(10)
        CHECK (payment_method IN ('CASH', 'PIX', 'CARD', 'OTHER')),
    ADD COLUMN IF NOT EXISTS tax_percent         NUMERIC(5, 4),
    ADD COLUMN IF NOT EXISTS loss_percent        NUMERIC(5, 4),
    ADD COLUMN IF NOT EXISTS payment_fee_percent NUMERIC(5, 4),
    ADD COLUMN IF NOT EXISTS channel_percent     NUMERIC(5, 4),
    ADD COLUMN IF NOT EXISTS channel_fixed       NUMERIC(12, 2),
    ADD COLUMN IF NOT EXISTS variable_costs      NUMERIC(12, 2),
    ADD COLUMN IF NOT EXISTS profit              NUMERIC(12, 2),
    ADD COLUMN IF NOT EXISTS realized_margin     NUMERIC(9, 4);

-- A margem informada e o lucro estimado viram legado (vendas antigas).
ALTER TABLE public.manual_sales ALTER COLUMN margin_percent DROP NOT NULL;
ALTER TABLE public.manual_sales ALTER COLUMN estimated_profit DROP NOT NULL;

-- Origem pode apontar para um canal com taxas (ex.: MERCADO LIVRE).
ALTER TABLE public.sales_origins
    ADD COLUMN IF NOT EXISTS channel_id UUID REFERENCES public.sales_channels(id) ON DELETE SET NULL;

-- Liga automaticamente origens e canais de mesmo nome.
UPDATE public.sales_origins origin
SET channel_id = channel.id
FROM public.sales_channels channel
WHERE origin.channel_id IS NULL
  AND UPPER(BTRIM(channel.name)) = UPPER(BTRIM(origin.name));
