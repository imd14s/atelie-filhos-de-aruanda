-- Snapshot color and size from the product variant at purchase time.
-- Ensures order details remain accurate even if the variant is later edited or deleted.
ALTER TABLE order_items ADD COLUMN color VARCHAR(50);
ALTER TABLE order_items ADD COLUMN size VARCHAR(50);
