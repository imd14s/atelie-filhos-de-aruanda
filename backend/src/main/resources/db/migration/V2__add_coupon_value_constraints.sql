-- ============================================================================
-- V2: Add CHECK constraints for coupon value limits
-- Business rules:
--   - PERCENTAGE coupons: value must be > 0 and <= 25
--   - FIXED coupons: value must be > 0 and <= 15
-- ============================================================================

ALTER TABLE public.coupons
    ADD CONSTRAINT chk_coupon_percentage_value
    CHECK (type <> 'PERCENTAGE' OR (value > 0 AND value <= 25));

ALTER TABLE public.coupons
    ADD CONSTRAINT chk_coupon_fixed_value
    CHECK (type <> 'FIXED' OR (value > 0 AND value <= 15));
