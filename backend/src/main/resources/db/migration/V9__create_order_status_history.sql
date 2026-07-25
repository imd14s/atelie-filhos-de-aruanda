CREATE TABLE public.order_status_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES public.orders(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    description TEXT
);

CREATE INDEX idx_osh_order ON public.order_status_history (order_id);
CREATE INDEX idx_osh_created ON public.order_status_history (created_at);
