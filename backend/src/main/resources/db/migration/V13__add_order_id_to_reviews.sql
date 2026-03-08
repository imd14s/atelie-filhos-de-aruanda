ALTER TABLE reviews ADD COLUMN order_id UUID;
CREATE INDEX idx_reviews_order_id ON reviews(order_id);
-- Comentário opcional: Vincular avaliações a pedidos para evitar dupla avaliação por produto em compras diferentes.
