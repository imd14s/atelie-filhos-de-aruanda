-- =============================================================================
-- V17: Controle Financeiro (vendas manuais, despesas, origens e parâmetros)
--
-- Registra a operação fora do site (feira, Mercado Livre, Instagram, etc.) para
-- que o painel mostre VGV, lucro estimado, despesas e resultado por período.
--
-- Decisões:
--   - Tabelas dedicadas: não toca em orders, products ou inventory. O VGV do
--     site continua vindo de orders e o estoque das variantes do catálogo
--     continua vindo de product_variants.
--   - Snapshot na venda: título, SKU, imagem e preço ficam congelados no
--     momento do lançamento, para que a história financeira não mude quando o
--     catálogo for renomeado ou repricado.
--   - variant_id NULL: venda de produto externo (não cadastrado no site).
--   - margin_percent em FRAÇÃO (0.5 = 50%): mesma convenção do cálculo de
--     preço de venda do catálogo.
--   - Sem FK para users: o identificador do autor fica como texto, igual à
--     auditoria, para não acoplar o financeiro ao esquema de identidade.
-- =============================================================================
CREATE TABLE IF NOT EXISTS public.sales_origins (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(60) NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.manual_sales (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sale_date DATE NOT NULL,
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    variant_id UUID REFERENCES public.product_variants(id) ON DELETE SET NULL,
    product_title VARCHAR(200) NOT NULL,
    product_sku VARCHAR(100),
    variant_label VARCHAR(200),
    product_image_url VARCHAR(500),
    unit_price NUMERIC(12, 2) NOT NULL CHECK (unit_price >= 0),
    gross_value NUMERIC(12, 2) NOT NULL CHECK (gross_value >= 0),
    origin_id UUID NOT NULL REFERENCES public.sales_origins(id),
    margin_percent NUMERIC(5, 4) NOT NULL CHECK (margin_percent >= 0 AND margin_percent <= 1),
    estimated_profit NUMERIC(12, 2) NOT NULL,
    affects_stock BOOLEAN NOT NULL DEFAULT true,
    stock_applied BOOLEAN NOT NULL DEFAULT false,
    notes VARCHAR(500),
    created_by VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.expenses (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    expense_date DATE NOT NULL,
    reason VARCHAR(200) NOT NULL,
    origin_id UUID NOT NULL REFERENCES public.sales_origins(id),
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0),
    notes VARCHAR(500),
    created_by VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.finance_settings (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    site_margin_percent NUMERIC(5, 4) CHECK (site_margin_percent >= 0 AND site_margin_percent <= 1),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_manual_sales_sale_date ON public.manual_sales (sale_date);
CREATE INDEX IF NOT EXISTS idx_manual_sales_origin ON public.manual_sales (origin_id);
CREATE INDEX IF NOT EXISTS idx_manual_sales_variant ON public.manual_sales (variant_id);
CREATE INDEX IF NOT EXISTS idx_expenses_expense_date ON public.expenses (expense_date);
CREATE INDEX IF NOT EXISTS idx_expenses_origin ON public.expenses (origin_id);

-- Origens usadas na planilha de controle e nos canais já operados.
INSERT INTO public.sales_origins (name)
VALUES ('FEIRA'), ('MERCADO LIVRE'), ('INSTAGRAM'), ('WHATSAPP'), ('SITE'), ('OUTRO')
ON CONFLICT (name) DO NOTHING;
