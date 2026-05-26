-- ============================================================================
-- Test-only: Add CHECK constraints for coupon value limits on H2.
-- Mirrors V2__add_coupon_value_constraints.sql for the H2 test database.
-- Uses DROP + ADD to be idempotent across test methods.
-- ============================================================================

ALTER TABLE coupons DROP CONSTRAINT IF EXISTS chk_coupon_percentage_value;
ALTER TABLE coupons DROP CONSTRAINT IF EXISTS chk_coupon_fixed_value;

ALTER TABLE coupons ADD CONSTRAINT chk_coupon_percentage_value
CHECK (type <> 'PERCENTAGE' OR (value > 0 AND value <= 25));

ALTER TABLE coupons ADD CONSTRAINT chk_coupon_fixed_value
CHECK (type <> 'FIXED' OR (value > 0 AND value <= 15));
