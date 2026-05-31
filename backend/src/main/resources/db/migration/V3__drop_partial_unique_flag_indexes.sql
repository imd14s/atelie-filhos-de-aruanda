--
-- Drop business-invariant partial unique indexes on mutable boolean flags.
--
-- Both indexes enforce a "single true row per group" rule at the database
-- level:
--   * idx_product_media_cover    : one is_cover=true per variant_id
--   * idx_product_variant_main   : one is_main=true   per product_id
--
-- This invariant belongs to the API, not the database. A partial unique index
-- is checked per-statement, so any operation that *swaps* the flag within a
-- single transaction breaks: when replacing a cover (or main variant),
-- Hibernate flushes the INSERT/UPDATE that sets the new true row BEFORE it
-- flushes the DELETE/UPDATE that clears the old true row. During that window
-- two rows carry the flag and Postgres rejects it with
-- "duplicate key value violates unique constraint" (SQLState 23505 -> 409).
--
-- The application already owns and guarantees the invariant:
--   * ProductVariantService.syncMedia        -> coverAssigned (at most one cover)
--   * ProductVariantService.update / delete   -> resetMainVariant + setIsMain
--   * ProductService.syncImagesFromVariants   -> exactly one main per product
--
-- Acceptable DB-level uniqueness (ids, emails, natural keys/slugs/codes, and
-- concurrency idempotency guards such as uq_webhook_event) is left untouched.
--

DROP INDEX IF EXISTS public.idx_product_media_cover;
DROP INDEX IF EXISTS public.idx_product_variant_main;
