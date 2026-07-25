CREATE TABLE public.shipping_quote_options (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_id UUID NOT NULL REFERENCES public.shipping_quotes(id) ON DELETE CASCADE,
    option_name VARCHAR(100) NOT NULL,
    price NUMERIC(10,2) NOT NULL,
    delivery_time INTEGER,
    free_shipping BOOLEAN NOT NULL DEFAULT false,
    provider_code VARCHAR(50)
);

CREATE INDEX idx_sqo_quote ON public.shipping_quote_options (quote_id);

ALTER TABLE public.shipping_quotes DROP COLUMN IF EXISTS response;
