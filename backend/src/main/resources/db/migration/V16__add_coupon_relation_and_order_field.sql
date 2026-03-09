-- Adiciona campo de código do cupom no pedido para auditoria
ALTER TABLE orders ADD COLUMN coupon_code VARCHAR(50);

-- Cria tabela para a @ElementCollection validProductIds do Cupom
CREATE TABLE coupon_products (
    coupon_id UUID NOT NULL REFERENCES coupons(id) ON DELETE CASCADE,
    product_id UUID NOT NULL,
    PRIMARY KEY (coupon_id, product_id)
);
