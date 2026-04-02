-- Ajuste de Integridade de Variantes em Carrinhos e Assinaturas
-- Resolve Erro 500 ao tentar remover/atualizar variantes vinculadas a itens pendentes

-- Carrinhos: Remove o item se a variante deixar de existir (CASCADE)
ALTER TABLE cart_items 
DROP CONSTRAINT IF EXISTS cart_items_variant_id_fkey;

ALTER TABLE cart_items 
ADD CONSTRAINT cart_items_variant_id_fkey 
FOREIGN KEY (variant_id) 
REFERENCES product_variants(id) 
ON DELETE CASCADE;

-- Assinaturas: Mantém o item mas desvincula a variante (SET NULL) para evitar cancelamentos acidentais
ALTER TABLE subscription_items 
DROP CONSTRAINT IF EXISTS subscription_items_variant_id_fkey;

ALTER TABLE subscription_items 
ADD CONSTRAINT subscription_items_variant_id_fkey 
FOREIGN KEY (variant_id) 
REFERENCES product_variants(id) 
ON DELETE SET NULL;
