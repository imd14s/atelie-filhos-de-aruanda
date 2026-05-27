-- Stores the human-readable shipping service name (e.g., "PAC", "SEDEX V2")
-- selected at checkout time, ensuring order details remain accurate even if
-- the carrier renames or discontinues the service later.
ALTER TABLE orders ADD COLUMN shipping_service_name VARCHAR(255);
