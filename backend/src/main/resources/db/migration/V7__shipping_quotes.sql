CREATE TABLE public.shipping_quotes (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    zip_code VARCHAR(9) NOT NULL,
    items_hash VARCHAR(64) NOT NULL,
    response JSONB NOT NULL,
    eligible BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_shipping_quotes_id ON public.shipping_quotes (id);
CREATE INDEX idx_shipping_quotes_expires_at ON public.shipping_quotes (expires_at);
