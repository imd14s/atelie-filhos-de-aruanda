-- migration para ajustar cascades e integridade na exclusão de produtos
-- Permite que o produto seja deletado fisicamente sem quebrar chaves estrangeiras.

-- 1. product_questions: Deleta em cascata
ALTER TABLE product_questions DROP CONSTRAINT IF EXISTS product_questions_product_id_fkey;
ALTER TABLE product_questions ADD CONSTRAINT product_questions_product_id_fkey 
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE;

-- 2. inventory_movements: Deleta em cascata (histórico granulado segue o produto)
ALTER TABLE inventory_movements DROP CONSTRAINT IF EXISTS inventory_movements_product_id_fkey;
ALTER TABLE inventory_movements ADD CONSTRAINT inventory_movements_product_id_fkey 
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE;

-- 3. subscription_items: Set null ou cascade? User disse que demais não importam.
ALTER TABLE subscription_items DROP CONSTRAINT IF EXISTS subscription_items_product_id_fkey;
ALTER TABLE subscription_items ADD CONSTRAINT subscription_items_product_id_fkey 
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE;

-- 4. product_subscriptions: Deleta em cascata
ALTER TABLE product_subscriptions DROP CONSTRAINT IF EXISTS product_subscriptions_product_id_fkey;
ALTER TABLE product_subscriptions ADD CONSTRAINT product_subscriptions_product_id_fkey 
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE;

-- 5. cart_items: Deleta em cascata
ALTER TABLE cart_items DROP CONSTRAINT IF EXISTS cart_items_product_id_fkey;
ALTER TABLE cart_items ADD CONSTRAINT cart_items_product_id_fkey 
    FOREIGN KEY (product_id) REFERENCES products(id) ON DELETE CASCADE;

-- 6. Garantir que order_items tenha as colunas certas (V1 já tem, apenas garantindo)
-- product_name, product_sku, product_image_url
-- As FKs de order_items já são ON DELETE SET NULL no V1.
