-- =============================================================================
-- V18: Insumos, Fichas de Precificação e Itens Avulsos de Estoque
--
-- Reproduz as abas INSUMOS, PRECIFICAÇÃO e ESTOQUE (itens avulsos) da planilha
-- controle_de_estoque.xlsx sem duplicar o estoque das variantes do catálogo,
-- que continuam usando product_variants + inventory_movements.
-- =============================================================================
CREATE TABLE IF NOT EXISTS public.supplies (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL UNIQUE,
    package_quantity NUMERIC(12, 3) NOT NULL CHECK (package_quantity > 0),
    unit VARCHAR(20) NOT NULL,
    package_price NUMERIC(12, 2) NOT NULL CHECK (package_price >= 0),
    active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.pricing_recipes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(160) NOT NULL,
    product_variant_id UUID REFERENCES public.product_variants(id) ON DELETE SET NULL,
    margin_percent NUMERIC(5, 4) NOT NULL CHECK (margin_percent >= 0 AND margin_percent <= 1),
    labor_cost NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (labor_cost >= 0),
    fixed_cost NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (fixed_cost >= 0),
    packaging_cost NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (packaging_cost >= 0),
    site_cost NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (site_cost >= 0),
    tax_percent NUMERIC(5, 4) NOT NULL DEFAULT 0 CHECK (tax_percent >= 0 AND tax_percent <= 1),
    platform_fee_percent NUMERIC(5, 4) NOT NULL DEFAULT 0 CHECK (platform_fee_percent >= 0 AND platform_fee_percent <= 1),
    loss_percent NUMERIC(5, 4) NOT NULL DEFAULT 0 CHECK (loss_percent >= 0 AND loss_percent <= 1),
    notes VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.pricing_recipe_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    recipe_id UUID NOT NULL REFERENCES public.pricing_recipes(id) ON DELETE CASCADE,
    supply_id UUID NOT NULL REFERENCES public.supplies(id),
    quantity NUMERIC(12, 3) NOT NULL CHECK (quantity > 0)
);

CREATE TABLE IF NOT EXISTS public.stock_items (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(160) NOT NULL UNIQUE,
    unit VARCHAR(20) NOT NULL,
    quantity NUMERIC(12, 3) NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    minimum_quantity NUMERIC(12, 3) NOT NULL DEFAULT 0 CHECK (minimum_quantity >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.stock_movements (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    stock_item_id UUID NOT NULL REFERENCES public.stock_items(id) ON DELETE CASCADE,
    movement_type VARCHAR(20) NOT NULL CHECK (movement_type IN ('IN', 'OUT', 'ADJUST')),
    quantity NUMERIC(12, 3) NOT NULL,
    reason VARCHAR(200) NOT NULL,
    reference_id VARCHAR(100),
    created_by VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_pricing_recipes_variant ON public.pricing_recipes (product_variant_id);
CREATE INDEX IF NOT EXISTS idx_pricing_recipe_items_recipe ON public.pricing_recipe_items (recipe_id);
CREATE INDEX IF NOT EXISTS idx_pricing_recipe_items_supply ON public.pricing_recipe_items (supply_id);
CREATE INDEX IF NOT EXISTS idx_stock_movements_item ON public.stock_movements (stock_item_id, created_at DESC);
