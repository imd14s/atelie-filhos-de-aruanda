-- =============================================================================
-- V19: Taxas fixas da empresa e canais de venda
--
-- A ficha de precificação passa a guardar apenas o custo de produção do
-- produto (insumos, mão de obra, custo fixo rateado e embalagem). As taxas que
-- pertencem à empresa (impostos MEI/DAS, custo do site, taxa de pagamento,
-- perda e devolução) e as taxas de cada canal de venda passam a ter cadastro
-- próprio, permitindo que o preço seja sugerido para cada canal.
-- =============================================================================
CREATE TABLE IF NOT EXISTS public.pricing_settings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    default_margin_percent NUMERIC(5, 4) NOT NULL DEFAULT 0.50
        CHECK (default_margin_percent >= 0 AND default_margin_percent <= 1),
    tax_percent NUMERIC(5, 4) NOT NULL DEFAULT 0.05
        CHECK (tax_percent >= 0 AND tax_percent <= 1),
    site_cost NUMERIC(12, 2) NOT NULL DEFAULT 1.20 CHECK (site_cost >= 0),
    payment_fee_percent NUMERIC(5, 4) NOT NULL DEFAULT 0.05
        CHECK (payment_fee_percent >= 0 AND payment_fee_percent <= 1),
    loss_percent NUMERIC(5, 4) NOT NULL DEFAULT 0.03
        CHECK (loss_percent >= 0 AND loss_percent <= 1),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- As taxas que existiam em cada ficha migram para a configuração única da
-- empresa (usa a ficha mais antiga para não perder os valores já publicados).
INSERT INTO public.pricing_settings (
    id, default_margin_percent, tax_percent, site_cost, payment_fee_percent, loss_percent)
SELECT gen_random_uuid(),
       COALESCE((SELECT margin_percent FROM public.pricing_recipes ORDER BY created_at LIMIT 1), 0.50),
       COALESCE((SELECT tax_percent FROM public.pricing_recipes ORDER BY created_at LIMIT 1), 0.05),
       COALESCE((SELECT site_cost FROM public.pricing_recipes ORDER BY created_at LIMIT 1), 1.20),
       COALESCE((SELECT platform_fee_percent FROM public.pricing_recipes ORDER BY created_at LIMIT 1), 0.05),
       COALESCE((SELECT loss_percent FROM public.pricing_recipes ORDER BY created_at LIMIT 1), 0.03)
WHERE NOT EXISTS (SELECT 1 FROM public.pricing_settings);

CREATE TABLE IF NOT EXISTS public.sales_channels (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT true,
    notes VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.sales_channel_fees (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    channel_id UUID NOT NULL REFERENCES public.sales_channels(id) ON DELETE CASCADE,
    description VARCHAR(160) NOT NULL,
    fee_type VARCHAR(20) NOT NULL CHECK (fee_type IN ('PERCENT', 'FIXED')),
    percent NUMERIC(5, 4) CHECK (percent >= 0 AND percent <= 1),
    amount NUMERIC(12, 2) CHECK (amount >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_sales_channel_fee_values CHECK (
        (fee_type = 'PERCENT' AND percent IS NOT NULL AND amount IS NULL)
        OR (fee_type = 'FIXED' AND amount IS NOT NULL AND percent IS NULL)
    )
);

CREATE INDEX IF NOT EXISTS idx_sales_channel_fees_channel ON public.sales_channel_fees (channel_id);

-- As taxas deixam de fazer parte da ficha: agora são configuração da empresa
-- ou do canal de venda.
ALTER TABLE public.pricing_recipes DROP COLUMN IF EXISTS site_cost;
ALTER TABLE public.pricing_recipes DROP COLUMN IF EXISTS tax_percent;
ALTER TABLE public.pricing_recipes DROP COLUMN IF EXISTS platform_fee_percent;
ALTER TABLE public.pricing_recipes DROP COLUMN IF EXISTS loss_percent;
