-- V50__rename_creator_to_affiliate.sql
-- Mega refatoração de nomenclatura: Creator ➔ Affiliate

-- 1. Renomear Tabelas
ALTER TABLE creators RENAME TO affiliates;
ALTER TABLE creator_coupons RENAME TO affiliate_coupons;
ALTER TABLE creator_commissions RENAME TO affiliate_commissions;
ALTER TABLE creator_support_messages RENAME TO affiliate_support_messages;

-- 2. Renomear Colunas de Referência nas tabelas de suporte
ALTER TABLE affiliate_coupons RENAME COLUMN creator_id TO affiliate_id;
ALTER TABLE affiliate_commissions RENAME COLUMN creator_id TO affiliate_id;
ALTER TABLE affiliate_support_messages RENAME COLUMN creator_id TO affiliate_id;

-- 3. Comentários para Atualização da Documentação do Schema
COMMENT ON TABLE affiliates IS 'Tabela que armazena os perfis de Afiliados do programa de parcerias.';
COMMENT ON TABLE affiliate_coupons IS 'Vínculos de cupons específicos para cada afiliado.';
COMMENT ON TABLE affiliate_commissions IS 'Registro de comissões geradas por vendas de afiliados.';
