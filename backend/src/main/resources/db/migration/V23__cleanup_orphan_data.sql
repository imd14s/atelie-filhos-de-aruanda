-- Migração para limpeza de dados órfãos ("fantasmas") e manutenção da integridade
-- Esta migração resolve inconsistências que podem causar Erros 500 no Analytics e Listagens.

-- 1. Limpeza de Reviews e Mídias
DELETE FROM review_media WHERE review_id NOT IN (SELECT id FROM reviews);
DELETE FROM reviews WHERE product_id NOT IN (SELECT id FROM products) OR user_id NOT IN (SELECT id FROM users);

-- 2. Limpeza de Carrinhos e Itens de Carrinho
DELETE FROM cart_items WHERE cart_id NOT IN (SELECT id FROM carts);
DELETE FROM carts WHERE user_id NOT IN (SELECT id FROM users);

-- 3. Limpeza de Histórico de Visualização e Favoritos
DELETE FROM product_view_history WHERE product_id NOT IN (SELECT id FROM products) OR user_id NOT IN (SELECT id FROM users);
DELETE FROM product_favorites WHERE product_id NOT IN (SELECT id FROM products) OR user_id NOT IN (SELECT id FROM users);

-- 4. Limpeza de Movimentações de Estoque órfãs
DELETE FROM inventory_movements WHERE product_id NOT IN (SELECT id FROM products);

-- 5. Limpeza de Integrações de Produto órfãs
DELETE FROM product_integrations WHERE product_id NOT IN (SELECT id FROM products);

-- 6. Garantia de consistência em tabelas de e-mail/marketing
DELETE FROM email_queue WHERE campaign_id IS NOT NULL AND campaign_id NOT IN (SELECT id FROM email_campaigns);
