-- V68__add_coupons_is_public_requires_subscription.sql
-- CouponEntity mapeia is_public e requires_subscription, CouponRequestDTO
-- expõe ambos. Colunas nunca foram criadas via migration (ddl-auto=update
-- as criou em dev silenciosamente).

ALTER TABLE coupons
    ADD COLUMN IF NOT EXISTS is_public BOOLEAN DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS requires_subscription BOOLEAN DEFAULT FALSE;
