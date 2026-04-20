-- Add variant_id column to product_favorites table (idempotent)
-- This allows users to favorite specific variants of a product
-- Uses default null UUID for product-level favorites

ALTER TABLE product_favorites ADD COLUMN IF NOT EXISTS variant_id UUID NOT NULL DEFAULT '00000000-0000-0000-0000-000000000000';

-- Drop existing PK
ALTER TABLE product_favorites DROP CONSTRAINT IF EXISTS product_favorites_pkey;

-- Add composite PK with default value for product-level favorites
ALTER TABLE product_favorites ADD PRIMARY KEY (user_id, product_id, variant_id);