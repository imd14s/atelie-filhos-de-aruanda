-- V50__rename_affiliate_to_affiliate.sql
-- Mega refatoração de nomenclatura: Affiliate ➔ Affiliate

-- 1. Renomear Tabelas
ALTER TABLE affiliates RENAME TO affiliates;
ALTER TABLE affiliate_coupons RENAME TO affiliate_coupons;
ALTER TABLE affiliate_commissions RENAME TO affiliate_commissions;
ALTER TABLE affiliate_support_messages RENAME TO affiliate_support_messages;

-- 2. Renomear Colunas de Referência nas tabelas de suporte
ALTER TABLE affiliate_coupons RENAME COLUMN affiliate_id TO affiliate_id;
ALTER TABLE affiliate_commissions RENAME COLUMN affiliate_id TO affiliate_id;
ALTER TABLE affiliate_support_messages RENAME COLUMN affiliate_id TO affiliate_id;

-- 3. Renomear Coluna na tabela de Pedidos (Vínculos de venda)
ALTER TABLE orders RENAME COLUMN affiliate_id TO affiliate_id;

-- 4. Comentários para Atualização da Documentação do Schema
COMMENT ON TABLE affiliates IS 'Tabela que armazena os perfis de Afiliados do programa de parcerias.';
COMMENT ON TABLE affiliate_coupons IS 'Vínculos de cupons específicos para cada afiliado.';
COMMENT ON TABLE affiliate_commissions IS 'Registro de comissões geradas por vendas de afiliados.';
COMMENT ON COLUMN orders.affiliate_id IS 'ID do afiliado que originou a venda via cupom ou link.';
