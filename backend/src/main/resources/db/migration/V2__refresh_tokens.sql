--
-- Refresh tokens with rotation + reuse detection (per RFC 6749 / OAuth 2.1).
--
-- Strategy:
-- * Opaque random token (256 bits) is hashed (SHA-256) before persistence.
--   The raw value is delivered to the client in an HttpOnly cookie and is
--   never stored on the server.
-- * Each rotation marks the old row as revoked and links replaced_by_id to
--   the new row. All tokens in a single login session share family_id so
--   a detected reuse can revoke the entire chain at once.
-- * app_id distinguishes store/dashboard sessions and keeps cookies scoped.
--

CREATE TABLE public.refresh_tokens (
    id uuid DEFAULT gen_random_uuid() NOT NULL,
    user_id uuid NOT NULL,
    token_hash varchar(64) NOT NULL,
    family_id uuid NOT NULL,
    app_id varchar(20) NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    created_at timestamp without time zone DEFAULT now() NOT NULL,
    revoked_at timestamp without time zone,
    replaced_by_id uuid,
    user_agent varchar(500),
    ip_address varchar(45)
);

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_pkey PRIMARY KEY (id);

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_token_hash_key UNIQUE (token_hash);

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_user_id_fkey FOREIGN KEY (user_id)
        REFERENCES public.users(id) ON DELETE CASCADE;

ALTER TABLE ONLY public.refresh_tokens
    ADD CONSTRAINT refresh_tokens_replaced_by_id_fkey FOREIGN KEY (replaced_by_id)
        REFERENCES public.refresh_tokens(id) ON DELETE SET NULL;

CREATE INDEX idx_refresh_tokens_user_id ON public.refresh_tokens USING btree (user_id);
CREATE INDEX idx_refresh_tokens_family_id ON public.refresh_tokens USING btree (family_id);
CREATE INDEX idx_refresh_tokens_expires_at ON public.refresh_tokens USING btree (expires_at);
