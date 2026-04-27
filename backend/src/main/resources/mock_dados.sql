-- ============================================================
-- MOCK DATA FOR DEVELOPMENT AND TESTING
-- ============================================================
-- Este arquivo contém dados simulados para testar a aplicacao.
-- Use apenas em ambientes de desenvolvimento e teste.
--
-- Como usar:
-- docker exec -i atelie_db psql -U atelie_user -d atelie_db < mock_dados.sql
--
-- Senha padrao para todos os usuarios: 123456
-- Hash BCrypt: $2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS
-- ============================================================

-- Limpar dados existentes (cuidado em producao!)
-- Primeiro remover dependencias
DELETE FROM analytics_events;
DELETE FROM affiliate_commissions;
DELETE FROM affiliate_coupons;
DELETE FROM coupon_usages;
DELETE FROM reviews;
DELETE FROM order_items;
DELETE FROM orders;
DELETE FROM cart_items;
DELETE FROM carts;
DELETE FROM affiliates;
DELETE FROM coupons;
DELETE FROM product_variants;
DELETE FROM products;
DELETE FROM categories;
DELETE FROM user_addresses;
DELETE FROM users WHERE email != 'admin@atelie.com';

-- ============================================================
-- USERS (15 usuarios)
-- ============================================================
-- Admin ja existe no sistema, inserir apenas se nao existir
INSERT INTO users (id, name, email, password, role, active, email_verified, cellphone, birth_date, gender, document, document_type, created_at, updated_at)
SELECT '00000000-0000-0000-0000-000000000001', 'Administrador Sistema', 'admin@atelie.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'ADMIN', true, true, '11999999999', '1990-01-15', 'MASCULINE', '12345678901', 'CPF', NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'admin@atelie.com');

-- Staff e Customers
INSERT INTO users (id, name, email, password, role, active, email_verified, cellphone, birth_date, gender, document, document_type, created_at, updated_at) VALUES

-- Staff
('00000000-0000-0000-0000-000000000002', 'Maria Gerente', 'maria@atelie.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'EMPLOYEE', true, true, '11988888888', '1985-03-20', 'FEMININE', '98765432109', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000003', 'Carlos Vendedor', 'carlos@atelie.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'EMPLOYEE', true, true, '11977777777', '1992-07-10', 'MASCULINE', '11122233344', 'CPF', NOW(), NOW()),

-- Customers
('00000000-0000-0000-0000-000000000004', 'Ana Paula Silva', 'ana.silva@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11966666666', '1988-12-05', 'FEMININE', '22233344455', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000005', 'Bruno Oliveira', 'bruno.oliveira@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11955555555', '1990-05-18', 'MASCULINE', '33344455566', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000006', 'Carla Mendes', 'carla.mendes@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11944444444', '1995-09-22', 'FEMININE', '44455566677', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000007', 'Daniel Santos', 'daniel.santos@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11933333333', '1987-02-14', 'MASCULINE', '55566677788', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000008', 'Elisa Costa', 'elisa.costa@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11922222222', '1993-08-30', 'FEMININE', '66677788899', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000009', 'Felipe Lima', 'felipe.lima@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11911111111', '1991-11-08', 'MASCULINE', '77788899900', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000010', 'Gabriela Ferreira', 'gabriela.ferreira@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11900000000', '1989-04-25', 'FEMININE', '88899900011', 'CPF', NOW(), NOW()),

-- Affiliates
('00000000-0000-0000-0000-000000000011', 'Influencer Paula', 'paula.influencer@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11899999999', '1994-06-12', 'FEMININE', '99900011122', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000012', 'YouTuber Marcos', 'marcos.youtuber@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11888888888', '1992-10-03', 'MASCULINE', '00011122233', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000013', 'Blogger Juliana', 'juliana.blogger@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11877777777', '1996-01-28', 'FEMININE', '11122233344', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000014', 'TikToker Renan', 'renan.tiktoker@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11866666666', '1998-07-15', 'MASCULINE', '22233344455', 'CPF', NOW(), NOW()),
('00000000-0000-0000-0000-000000000015', 'Instagrammer Bianca', 'bianca.instagram@email.com', '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS', 'CUSTOMER', true, true, '11855555555', '1995-12-20', 'FEMININE', '33344455566', 'CPF', NOW(), NOW());

-- ============================================================
-- USER ADDRESSES (12 enderecos)
-- ============================================================
INSERT INTO user_addresses (id, user_id, label, street, number, complement, neighborhood, city, state, zip_code, is_default, created_at) VALUES
('10000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000004', 'Casa', 'Rua das Flores', '123', 'Apto 45', 'Jardim Primavera', 'Sao Paulo', 'SP', '01234567', true, NOW()),
('10000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000004', 'Trabalho', 'Av. Paulista', '1000', 'Sala 501', 'Bela Vista', 'Sao Paulo', 'SP', '01310100', false, NOW()),
('10000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000005', 'Casa', 'Rua dos Pinheiros', '456', NULL, 'Pinheiros', 'Sao Paulo', 'SP', '05422100', true, NOW()),
('10000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000006', 'Casa', 'Av. Brasil', '789', 'Casa 2', 'Jardim America', 'Rio de Janeiro', 'RJ', '22041001', true, NOW()),
('10000000-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000000007', 'Casa', 'Rua XV de Novembro', '321', 'Loja', 'Centro', 'Curitiba', 'PR', '80020010', true, NOW()),
('10000000-0000-0000-0000-000000000006', '00000000-0000-0000-0000-000000000008', 'Casa', 'Av. Beira Mar', '555', NULL, 'Beira Mar', 'Florianopolis', 'SC', '88015020', true, NOW()),
('10000000-0000-0000-0000-000000000007', '00000000-0000-0000-0000-000000000009', 'Casa', 'Rua Augusta', '1111', 'Cobertura', 'Consolacao', 'Sao Paulo', 'SP', '01305000', true, NOW()),
('10000000-0000-0000-0000-000000000008', '00000000-0000-0000-0000-000000000010', 'Casa', 'Av. Atlantica', '2000', NULL, 'Copacabana', 'Rio de Janeiro', 'RJ', '22021001', true, NOW()),
('10000000-0000-0000-0000-000000000009', '00000000-0000-0000-0000-000000000011', 'Casa', 'Rua Oscar Freire', '777', 'Apto 12', 'Jardins', 'Sao Paulo', 'SP', '01426001', true, NOW()),
('10000000-0000-0000-0000-000000000010', '00000000-0000-0000-0000-000000000012', 'Casa', 'Av. Nossa Senhora de Copacabana', '300', 'Apto 801', 'Copacabana', 'Rio de Janeiro', 'RJ', '22061000', true, NOW()),
('10000000-0000-0000-0000-000000000011', '00000000-0000-0000-0000-000000000013', 'Casa', 'Rua Hyman Masuda', '150', NULL, 'Vila Madalena', 'Sao Paulo', 'SP', '05435000', true, NOW()),
('10000000-0000-0000-0000-000000000012', '00000000-0000-0000-0000-000000000014', 'Casa', 'Av. Ipiranga', '500', 'Conj 1801', 'Republica', 'Sao Paulo', 'SP', '01046010', true, NOW());

-- ============================================================
-- CATEGORIES (10 categorias)
-- ============================================================
INSERT INTO categories (id, name, slug, description, active, created_at, updated_at) VALUES
('20000000-0000-0000-0000-000000000001', 'Vestidos', 'vestidos', 'Vestidos femininos para todas as ocasioes - festas, casual, trabalho', true, NOW(), NOW()),
('20000000-0000-0000-0000-000000000002', 'Blusas', 'blusas', 'Blusas e camisetas femininas em diversos estilos e tecidos', true, NOW(), NOW()),
('20000000-0000-0000-0000-000000000003', 'Calcados', 'calcados', 'Sapatos, tenis, sandalias e saltos para mulheres modernas', true, NOW(), NOW()),
('20000000-0000-0000-0000-000000000004', 'Bolsas', 'bolsas', 'Bolsas de couro, tecido e sintetico para uso diario e festas', true, NOW(), NOW()),
('20000000-0000-0000-0000-000000000005', 'Acessorios', 'acessorios', 'Bijuterias, colares, brincos, pulseiras e acessorios femininos', true, NOW(), NOW()),
('20000000-0000-0000-0000-000000000006', 'Shorts e Saias', 'shorts-e-saias', 'Shorts e saias para looks casuais e elegantes', true, NOW(), NOW()),
('20000000-0000-0000-0000-000000000007', 'Pijamas', 'pijamas', 'Pijamas confortaveis e elegantes para dormir', true, NOW(), NOW()),
('20000000-0000-0000-0000-000000000008', 'Fitness', 'fitness', 'Roupas e acessorios para academia e esportes', true, NOW(), NOW()),
('20000000-0000-0000-0000-000000000009', 'Plus Size', 'plus-size', 'Roupas femininas plus size com estilo e conforto', true, NOW(), NOW()),
('20000000-0000-0000-0000-000000000010', 'Infantil', 'infantil', 'Roupas e acessorios infantis para meninas', true, NOW(), NOW());

-- ============================================================
-- PRODUCTS (20 produtos)
-- Observacao: Campos como name, description, price, stock, etc. estao na tabela product_variants
-- ============================================================
INSERT INTO products (id, category_id, slug, active, created_at, updated_at) VALUES
-- Vestidos
('30000000-0000-0000-0000-000000000001', '20000000-0000-0000-0000-000000000001', 'vestido-midi-floral', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000002', '20000000-0000-0000-0000-000000000001', 'vestido-longo-cetim', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000001', 'vestido-curto-rodado', true, NOW(), NOW()),
-- Blusas
('30000000-0000-0000-0000-000000000004', '20000000-0000-0000-0000-000000000002', 'blusa-cropped-renda', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000005', '20000000-0000-0000-0000-000000000002', 'camiseta-basica-premium', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000006', '20000000-0000-0000-0000-000000000002', 'blusa-social-manga-longa', true, NOW(), NOW()),
-- Calcados
('30000000-0000-0000-0000-000000000007', '20000000-0000-0000-0000-000000000003', 'sapatilha-salto-alto-vermelho', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000008', '20000000-0000-0000-0000-000000000003', 'tenis-casual-branco', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000009', '20000000-0000-0000-0000-000000000003', 'sandalia-rasteira-couro', true, NOW(), NOW()),
-- Bolsas
('30000000-0000-0000-0000-000000000010', '20000000-0000-0000-0000-000000000004', 'bolsa-tote-couro-marrom', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000011', '20000000-0000-0000-0000-000000000004', 'clutch-festa-dourada', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000012', '20000000-0000-0000-0000-000000000004', 'mochila-casual-preta', true, NOW(), NOW()),
-- Acessorios
('30000000-0000-0000-0000-000000000013', '20000000-0000-0000-0000-000000000005', 'colar-coracao-prata', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000014', '20000000-0000-0000-0000-000000000005', 'brinco-argola-dourada', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000015', '20000000-0000-0000-0000-000000000005', 'pulseira-charm-rosas', true, NOW(), NOW()),
-- Shorts e Saias
('30000000-0000-0000-0000-000000000016', '20000000-0000-0000-0000-000000000006', 'saia-midi-plissada', true, NOW(), NOW()),
('30000000-0000-0000-0000-000000000017', '20000000-0000-0000-0000-000000000006', 'shorts-jeans-destroyed', true, NOW(), NOW()),
-- Fitness
('30000000-0000-0000-0000-000000000018', '20000000-0000-0000-0000-000000000008', 'legging-fitness-estampada', true, NOW(), NOW()),
-- Plus Size
('30000000-0000-0000-0000-000000000019', '20000000-0000-0000-0000-000000000009', 'vestido-plus-size-elegante', true, NOW(), NOW()),
-- Infantil
('30000000-0000-0000-0000-000000000020', '20000000-0000-0000-0000-000000000010', 'vestido-infantil-princesa', true, NOW(), NOW());

-- ============================================================
-- PRODUCT VARIANTS (41 variantes - cores e tamanhos)
-- Inclui todos os campos do schema: original_price, weight, height, width, length
-- ============================================================
INSERT INTO product_variants (id, product_id, product_sku, variant_name, variant_description, price, original_price, stock_quantity, weight, height, width, length, variant_color, variant_size, is_main, active, created_at, updated_at) VALUES
-- Vestido Midi Floral - Tamanhos
('40000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', 'VMF-P', 'Vestido Midi Floral P', 'Vestido midi estampado com flores, tecido leve e fluido', 189.90, 249.90, 15, 0.350, 90, 40, 5, 'Floral', 'P', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000001', 'VMF-M', 'Vestido Midi Floral M', 'Vestido midi estampado com flores, tecido leve e fluido', 189.90, 249.90, 18, 0.350, 90, 40, 5, 'Floral', 'M', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000003', '30000000-0000-0000-0000-000000000001', 'VMF-G', 'Vestido Midi Floral G', 'Vestido midi estampado com flores, tecido leve e fluido', 189.90, 249.90, 12, 0.350, 90, 40, 5, 'Floral', 'G', false, true, NOW(), NOW()),

-- Vestido Longo Cetim - Cores e Tamanhos
('40000000-0000-0000-0000-000000000004', '30000000-0000-0000-0000-000000000002', 'VLC-V-P', 'Vestido Longo Cetim Vermelho P', 'Vestido longo de cetim para festas e eventos especiais', 459.90, 599.90, 8, 0.500, 120, 50, 3, 'Vermelho', 'P', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000005', '30000000-0000-0000-0000-000000000002', 'VLC-V-M', 'Vestido Longo Cetim Vermelho M', 'Vestido longo de cetim para festas e eventos especiais', 459.90, 599.90, 7, 0.500, 120, 50, 3, 'Vermelho', 'M', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000006', '30000000-0000-0000-0000-000000000002', 'VLC-A-P', 'Vestido Longo Cetim Azul P', 'Vestido longo de cetim para festas e eventos especiais', 459.90, 599.90, 8, 0.500, 120, 50, 3, 'Azul Royal', 'P', false, true, NOW(), NOW()),

-- Vestido Curto Rodado - Cores
('40000000-0000-0000-0000-000000000007', '30000000-0000-0000-0000-000000000003', 'VCR-ROS', 'Vestido Curto Rodado Rosa', 'Vestido curto com saia rodada, perfeito para dias quentes', 129.90, 169.90, 25, 0.250, 60, 35, 4, 'Rosa', 'M', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000008', '30000000-0000-0000-0000-000000000003', 'VCR-PRT', 'Vestido Curto Rodado Preto', 'Vestido curto com saia rodada, perfeito para dias quentes', 129.90, 169.90, 22, 0.250, 60, 35, 4, 'Preto', 'M', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000009', '30000000-0000-0000-0000-000000000003', 'VCR-BR', 'Vestido Curto Rodado Branco', 'Vestido curto com saia rodada, perfeito para dias quentes', 129.90, 169.90, 20, 0.250, 60, 35, 4, 'Branco', 'M', false, true, NOW(), NOW()),

-- Blusa Cropped Renda - Tamanhos
('40000000-0000-0000-0000-000000000010', '30000000-0000-0000-0000-000000000004', 'BCR-P', 'Blusa Cropped Renda P', 'Blusa cropped em renda delicada, ideal para looks romanticos', 89.90, 119.90, 30, 0.150, 30, 25, 2, 'Branco', 'P', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000011', '30000000-0000-0000-0000-000000000004', 'BCR-M', 'Blusa Cropped Renda M', 'Blusa cropped em renda delicada, ideal para looks romanticos', 89.90, 119.90, 35, 0.150, 30, 25, 2, 'Branco', 'M', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000012', '30000000-0000-0000-0000-000000000004', 'BCR-G', 'Blusa Cropped Renda G', 'Blusa cropped em renda delicada, ideal para looks romanticos', 89.90, 119.90, 24, 0.150, 30, 25, 2, 'Branco', 'G', false, true, NOW(), NOW()),

-- Camiseta Basica Premium - Cores
('40000000-0000-0000-0000-000000000013', '30000000-0000-0000-0000-000000000005', 'CBP-BR', 'Camiseta Basica Branca', 'Camiseta basica em algodao de alta qualidade', 59.90, 79.90, 50, 0.120, 25, 30, 1, 'Branco', 'M', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000014', '30000000-0000-0000-0000-000000000005', 'CBP-PR', 'Camiseta Basica Preta', 'Camiseta basica em algodao de alta qualidade', 59.90, 79.90, 50, 0.120, 25, 30, 1, 'Preto', 'M', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000015', '30000000-0000-0000-0000-000000000005', 'CBP-CZ', 'Camiseta Basica Cinza', 'Camiseta basica em algodao de alta qualidade', 59.90, 79.90, 50, 0.120, 25, 30, 1, 'Cinza', 'M', false, true, NOW(), NOW()),

-- Tenis Casual Branco - Tamanhos
('40000000-0000-0000-0000-000000000016', '30000000-0000-0000-0000-000000000008', 'TCB-35', 'Tenis Casual 35', 'Tenis casual branco, confortavel para uso diario', 199.90, 269.90, 8, 0.800, 12, 22, 30, 'Branco', '35', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000017', '30000000-0000-0000-0000-000000000008', 'TCB-36', 'Tenis Casual 36', 'Tenis casual branco, confortavel para uso diario', 199.90, 269.90, 10, 0.800, 12, 22, 30, 'Branco', '36', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000018', '30000000-0000-0000-0000-000000000008', 'TCB-37', 'Tenis Casual 37', 'Tenis casual branco, confortavel para uso diario', 199.90, 269.90, 8, 0.800, 12, 22, 30, 'Branco', '37', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000019', '30000000-0000-0000-0000-000000000008', 'TCB-38', 'Tenis Casual 38', 'Tenis casual branco, confortavel para uso diario', 199.90, 269.90, 12, 0.800, 12, 22, 30, 'Branco', '38', false, true, NOW(), NOW()),

-- Sapatilha Salto Alto Vermelho - Tamanhos
('40000000-0000-0000-0000-000000000020', '30000000-0000-0000-0000-000000000007', 'SSA-34', 'Sapatilha Salto 34', 'Sapatilha com salto de 12cm, design elegante e sofisticado', 259.90, 349.90, 6, 0.600, 15, 20, 28, 'Vermelho', '34', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000021', '30000000-0000-0000-0000-000000000007', 'SSA-35', 'Sapatilha Salto 35', 'Sapatilha com salto de 12cm, design elegante e sofisticado', 259.90, 349.90, 7, 0.600, 15, 20, 28, 'Vermelho', '35', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000022', '30000000-0000-0000-0000-000000000007', 'SSA-36', 'Sapatilha Salto 36', 'Sapatilha com salto de 12cm, design elegante e sofisticado', 259.90, 349.90, 5, 0.600, 15, 20, 28, 'Vermelho', '36', false, true, NOW(), NOW()),

-- Bolsa Tote Couro Marrom
('40000000-0000-0000-0000-000000000023', '30000000-0000-0000-0000-000000000010', 'BTC-MR', 'Bolsa Tote Marrom', 'Bolsa tote em couro legitimo, espacosa e elegante', 399.90, 529.90, 19, 0.800, 35, 40, 15, 'Marrom', 'U', true, true, NOW(), NOW()),

-- Clutch Festa Dourada
('40000000-0000-0000-0000-000000000024', '30000000-0000-0000-0000-000000000011', 'CF-DOR', 'Clutch Dourada', 'Clutch para festas com acabamento dourado', 189.90, 249.90, 35, 0.300, 15, 25, 8, 'Dourado', 'U', true, true, NOW(), NOW()),

-- Colar Coracao Prata
('40000000-0000-0000-0000-000000000025', '30000000-0000-0000-0000-000000000013', 'CC-PR', 'Colar Coracao Prata', 'Colar com pingente de coracao em prata 925', 129.90, 169.90, 73, 0.050, 5, 10, 2, 'Prata', 'U', true, true, NOW(), NOW()),

-- Brinco Argola Dourada
('40000000-0000-0000-0000-000000000026', '30000000-0000-0000-0000-000000000014', 'BA-DOR', 'Brinco Argola Dourada', 'Brinco de argola banhado a ouro 18k', 79.90, 99.90, 95, 0.020, 3, 5, 1, 'Dourado', 'U', true, true, NOW(), NOW()),

-- Saia Midi Plissada - Tamanhos
('40000000-0000-0000-0000-000000000027', '30000000-0000-0000-0000-000000000016', 'SMP-P', 'Saia Midi Plissada P', 'Saia midi plissada em tecido fluido', 159.90, 209.90, 12, 0.300, 70, 40, 5, 'Preto', 'P', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000028', '30000000-0000-0000-0000-000000000016', 'SMP-M', 'Saia Midi Plissada M', 'Saia midi plissada em tecido fluido', 159.90, 209.90, 15, 0.300, 70, 40, 5, 'Preto', 'M', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000029', '30000000-0000-0000-0000-000000000016', 'SMP-G', 'Saia Midi Plissada G', 'Saia midi plissada em tecido fluido', 159.90, 209.90, 11, 0.300, 70, 40, 5, 'Preto', 'G', false, true, NOW(), NOW()),

-- Shorts Jeans Destroyed - Tamanhos
('40000000-0000-0000-0000-000000000030', '30000000-0000-0000-0000-000000000017', 'SJD-36', 'Shorts Jeans 36', 'Shorts jeans com acabamento destroyed', 109.90, 149.90, 15, 0.350, 30, 45, 4, 'Azul', '36', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000031', '30000000-0000-0000-0000-000000000017', 'SJD-38', 'Shorts Jeans 38', 'Shorts jeans com acabamento destroyed', 109.90, 149.90, 18, 0.350, 30, 45, 4, 'Azul', '38', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000032', '30000000-0000-0000-0000-000000000017', 'SJD-40', 'Shorts Jeans 40', 'Shorts jeans com acabamento destroyed', 109.90, 149.90, 23, 0.350, 30, 45, 4, 'Azul', '40', false, true, NOW(), NOW()),

-- Legging Fitness Estampada - Tamanhos
('40000000-0000-0000-0000-000000000033', '30000000-0000-0000-0000-000000000018', 'LF-P', 'Legging Fitness P', 'Legging com estampa moderna, tecido com compressao', 139.90, 179.90, 15, 0.250, 90, 35, 3, 'Estampado', 'P', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000034', '30000000-0000-0000-0000-000000000018', 'LF-M', 'Legging Fitness M', 'Legging com estampa moderna, tecido com compressao', 139.90, 179.90, 18, 0.250, 90, 35, 3, 'Estampado', 'M', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000035', '30000000-0000-0000-0000-000000000018', 'LF-G', 'Legging Fitness G', 'Legging com estampa moderna, tecido com compressao', 139.90, 179.90, 11, 0.250, 90, 35, 3, 'Estampado', 'G', false, true, NOW(), NOW()),

-- Vestido Plus Size Elegante - Tamanhos
('40000000-0000-0000-0000-000000000036', '30000000-0000-0000-0000-000000000019', 'VPS-46', 'Vestido Plus Size 46', 'Vestido plus size em tecido fluido com cinto', 229.90, 299.90, 10, 0.450, 100, 50, 5, 'Vinho', '46', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000037', '30000000-0000-0000-0000-000000000019', 'VPS-48', 'Vestido Plus Size 48', 'Vestido plus size em tecido fluido com cinto', 229.90, 299.90, 9, 0.450, 100, 50, 5, 'Vinho', '48', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000038', '30000000-0000-0000-0000-000000000019', 'VPS-50', 'Vestido Plus Size 50', 'Vestido plus size em tecido fluido com cinto', 229.90, 299.90, 8, 0.450, 100, 50, 5, 'Vinho', '50', false, true, NOW(), NOW()),

-- Vestido Infantil Princesa - Tamanhos
('40000000-0000-0000-0000-000000000039', '30000000-0000-0000-0000-000000000020', 'VIP-6', 'Vestido Infantil 6 anos', 'Vestido infantil estilo princesa com saia volumosa', 119.90, 159.90, 12, 0.250, 60, 40, 4, 'Rosa', '6', true, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000040', '30000000-0000-0000-0000-000000000020', 'VIP-8', 'Vestido Infantil 8 anos', 'Vestido infantil estilo princesa com saia volumosa', 119.90, 159.90, 11, 0.250, 60, 40, 4, 'Rosa', '8', false, true, NOW(), NOW()),
('40000000-0000-0000-0000-000000000041', '30000000-0000-0000-0000-000000000020', 'VIP-10', 'Vestido Infantil 10 anos', 'Vestido infantil estilo princesa com saia volumosa', 119.90, 159.90, 10, 0.250, 60, 40, 4, 'Rosa', '10', false, true, NOW(), NOW()),
-- Blusa Social Manga Longa
('40000000-0000-0000-0000-000000000042', '30000000-0000-0000-0000-000000000006', 'BSML-U', 'Blusa Social Manga Longa U', 'Blusa social elegante com manga longa', 149.90, 199.90, 20, 0.250, 60, 40, 2, 'Branco', 'U', true, true, NOW(), NOW()),
-- Sandalia Rasteira Couro
('40000000-0000-0000-0000-000000000043', '30000000-0000-0000-0000-000000000009', 'SRC-37', 'Sandalia Rasteira Couro 37', 'Sandalia rasteira confortavel em couro', 79.90, 99.90, 30, 0.400, 10, 20, 25, 'Marrom', '37', true, true, NOW(), NOW()),
-- Mochila Casual Preta
('40000000-0000-0000-0000-000000000044', '30000000-0000-0000-0000-000000000012', 'MCP-U', 'Mochila Casual Preta U', 'Mochila casual resistente e espacosa', 169.90, 219.90, 15, 0.700, 45, 30, 15, 'Preto', 'U', true, true, NOW(), NOW()),
-- Pulseira Charm Rosas
('40000000-0000-0000-0000-000000000045', '30000000-0000-0000-0000-000000000015', 'PCR-U', 'Pulseira Charm Rosas U', 'Pulseira delicada com charms de rosas', 59.90, 79.90, 40, 0.030, 2, 8, 1, 'Prata', 'U', true, true, NOW(), NOW());

-- ============================================================
-- COUPONS (10 cupons)
-- ============================================================
INSERT INTO coupons (id, code, type, value, start_date, end_date, usage_limit, usage_limit_per_user, min_purchase_value, active, is_public, created_at, updated_at) VALUES
('50000000-0000-0000-0000-000000000001', 'BEMVINDO10', 'PERCENTAGE', 10.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '365 days', 1000, 1, 100.00, true, true, NOW(), NOW()),
('50000000-0000-0000-0000-000000000002', 'PRIMEIRACOMPRA', 'FIXED', 30.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '365 days', 500, 1, 150.00, true, true, NOW(), NOW()),
('50000000-0000-0000-0000-000000000003', 'VERAO2024', 'PERCENTAGE', 15.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '90 days', 200, 2, 200.00, true, true, NOW(), NOW()),
('50000000-0000-0000-0000-000000000004', 'FRETEGRATIS', 'FIXED', 25.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '60 days', 300, 1, 80.00, true, true, NOW(), NOW()),
('50000000-0000-0000-0000-000000000005', 'VIP20', 'PERCENTAGE', 20.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '180 days', 100, 3, 300.00, true, false, NOW(), NOW()),
('50000000-0000-0000-0000-000000000006', 'NATAL50', 'FIXED', 50.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '120 days', 150, 1, 400.00, true, true, NOW(), NOW()),
('50000000-0000-0000-0000-000000000007', 'INFLUENCER15', 'PERCENTAGE', 15.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '365 days', 500, 5, 100.00, true, false, NOW(), NOW()),
('50000000-0000-0000-0000-000000000008', 'ANIVERSARIO', 'PERCENTAGE', 25.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '30 days', 50, 1, 200.00, true, false, NOW(), NOW()),
('50000000-0000-0000-0000-000000000009', 'FLASH5', 'FIXED', 5.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '7 days', 1000, 10, 50.00, true, true, NOW(), NOW()),
('50000000-0000-0000-0000-000000000010', 'EXCLUSIVO30', 'PERCENTAGE', 30.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '90 days', 20, 1, 500.00, true, false, NOW(), NOW());

-- ============================================================
-- AFFILIATES (10 afiliados aprovados)
-- ============================================================
INSERT INTO affiliates (id, user_id, status, code, commission_rate, email, name, applied_at, approved_at, bank_code, bank_agency, bank_account, bank_account_type, pix_key, created_at, updated_at) VALUES
('60000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000011', 'APPROVED', 'PAULA10', 12.00, 'paula.influencer@email.com', 'Influencer Paula', NOW() - INTERVAL '60 days', NOW() - INTERVAL '55 days', '001', '1234', '56789-0', 'CHECKING', 'paula@email.com', NOW() - INTERVAL '60 days', NOW()),
('60000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000012', 'APPROVED', 'MARCOS15', 15.00, 'marcos.youtuber@email.com', 'YouTuber Marcos', NOW() - INTERVAL '45 days', NOW() - INTERVAL '40 days', '341', '5678', '12345-6', 'SAVINGS', 'marcos@pix.com', NOW() - INTERVAL '45 days', NOW()),
('60000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000013', 'APPROVED', 'JULIANA20', 10.00, 'juliana.blogger@email.com', 'Blogger Juliana', NOW() - INTERVAL '30 days', NOW() - INTERVAL '25 days', '237', '9012', '34567-8', 'CHECKING', 'juliana@blog.com', NOW() - INTERVAL '30 days', NOW()),
('60000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000014', 'APPROVED', 'RENAN12', 12.00, 'renan.tiktoker@email.com', 'TikToker Renan', NOW() - INTERVAL '20 days', NOW() - INTERVAL '15 days', '104', '3456', '78901-2', 'CHECKING', 'renan.tiktok@email.com', NOW() - INTERVAL '20 days', NOW()),
('60000000-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000000015', 'APPROVED', 'BIANCA10', 10.00, 'bianca.instagram@email.com', 'Instagrammer Bianca', NOW() - INTERVAL '15 days', NOW() - INTERVAL '10 days', '033', '7890', '12345-6', 'SAVINGS', 'bianca@insta.com', NOW() - INTERVAL '15 days', NOW()),
('60000000-0000-0000-0000-000000000006', '00000000-0000-0000-0000-000000000004', 'APPROVED', 'ANA2024', 10.00, 'ana.silva@email.com', 'Ana Paula Silva', NOW() - INTERVAL '90 days', NOW() - INTERVAL '85 days', '001', '1111', '22222-3', 'CHECKING', 'ana.silva@pix.com', NOW() - INTERVAL '90 days', NOW()),
('60000000-0000-0000-0000-000000000007', '00000000-0000-0000-0000-000000000005', 'APPROVED', 'BRUNO15', 15.00, 'bruno.oliveira@email.com', 'Bruno Oliveira', NOW() - INTERVAL '75 days', NOW() - INTERVAL '70 days', '341', '2222', '33333-4', 'SAVINGS', 'bruno@email.com', NOW() - INTERVAL '75 days', NOW()),
('60000000-0000-0000-0000-000000000008', '00000000-0000-0000-0000-000000000006', 'APPROVED', 'CARLA12', 12.00, 'carla.mendes@email.com', 'Carla Mendes', NOW() - INTERVAL '60 days', NOW() - INTERVAL '55 days', '237', '3333', '44444-5', 'CHECKING', 'carla.mendes@pix.com', NOW() - INTERVAL '60 days', NOW()),
('60000000-0000-0000-0000-000000000009', '00000000-0000-0000-0000-000000000007', 'APPROVED', 'DANIEL10', 10.00, 'daniel.santos@email.com', 'Daniel Santos', NOW() - INTERVAL '50 days', NOW() - INTERVAL '45 days', '104', '4444', '55555-6', 'CHECKING', 'daniel@pix.com', NOW() - INTERVAL '50 days', NOW()),
('60000000-0000-0000-0000-000000000010', '00000000-0000-0000-0000-000000000008', 'APPROVED', 'ELISA20', 20.00, 'elisa.costa@email.com', 'Elisa Costa', NOW() - INTERVAL '40 days', NOW() - INTERVAL '35 days', '033', '5555', '66666-7', 'SAVINGS', 'elisa@pix.com', NOW() - INTERVAL '40 days', NOW());

-- ============================================================
-- AFFILIATE COUPONS (relaciona cupons com afiliados)
-- ============================================================
INSERT INTO affiliate_coupons (affiliate_id, coupon_id) VALUES
('60000000-0000-0000-0000-000000000001', '50000000-0000-0000-0000-000000000007'),
('60000000-0000-0000-0000-000000000002', '50000000-0000-0000-0000-000000000007'),
('60000000-0000-0000-0000-000000000003', '50000000-0000-0000-0000-000000000008'),
('60000000-0000-0000-0000-000000000004', '50000000-0000-0000-0000-000000000007'),
('60000000-0000-0000-0000-000000000005', '50000000-0000-0000-0000-000000000007'),
('60000000-0000-0000-0000-000000000006', '50000000-0000-0000-0000-000000000008'),
('60000000-0000-0000-0000-000000000007', '50000000-0000-0000-0000-000000000005'),
('60000000-0000-0000-0000-000000000008', '50000000-0000-0000-0000-000000000007'),
('60000000-0000-0000-0000-000000000009', '50000000-0000-0000-0000-000000000010'),
('60000000-0000-0000-0000-000000000010', '50000000-0000-0000-0000-000000000005');

-- ============================================================
-- ORDERS (20 pedidos com diferentes status)
-- ============================================================
INSERT INTO orders (id, user_id, customer_name, customer_email, customer_phone, customer_document, status, total_amount, payment_method, discount, shipping_cost, shipping_street, shipping_number, shipping_complement, shipping_neighborhood, shipping_city, shipping_state, shipping_zip_code, coupon_code, source, order_number, created_at, updated_at) VALUES
-- Pedidos entregues
('70000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000004', 'Ana Paula Silva', 'ana.silva@email.com', '11966666666', '22233344455', 'DELIVERED', 419.80, 'PIX', 42.00, 15.00, 'Rua das Flores', '123', 'Apto 45', 'Jardim Primavera', 'Sao Paulo', 'SP', '01234567', 'BEMVINDO10', 'WEBSITE', '0000000000001', NOW() - INTERVAL '30 days', NOW() - INTERVAL '25 days'),
('70000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000005', 'Bruno Oliveira', 'bruno.oliveira@email.com', '11955555555', '33344455566', 'DELIVERED', 289.90, 'CREDIT_CARD', 0.00, 20.00, 'Rua dos Pinheiros', '456', NULL, 'Pinheiros', 'Sao Paulo', 'SP', '05422100', NULL, 'WEBSITE', '0000000000002', NOW() - INTERVAL '25 days', NOW() - INTERVAL '20 days'),('70000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000006', 'Carla Mendes', 'carla.mendes@email.com', '11944444444', '44455566677', 'DELIVERED', 549.80, 'PIX', 82.47, 15.00, 'Av. Brasil', '789', 'Casa 2', 'Jardim America', 'Rio de Janeiro', 'RJ', '22041001', 'VERAO2024', 'MOBILE', '0000000000003', NOW() - INTERVAL '20 days', NOW() - INTERVAL '15 days'),
('70000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000007', 'Daniel Santos', 'daniel.santos@email.com', '11933333333', '55566677788', 'DELIVERED', 189.90, 'CREDIT_CARD', 0.00, 15.00, 'Rua XV de Novembro', '321', 'Loja', 'Centro', 'Curitiba', 'PR', '80020010', NULL, 'WEBSITE', '0000000000004', NOW() - INTERVAL '18 days', NOW() - INTERVAL '12 days'),
('70000000-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000000008', 'Elisa Costa', 'elisa.costa@email.com', '11922222222', '66677788899', 'DELIVERED', 379.80, 'BOLETO', 57.00, 20.00, 'Av. Beira Mar', '555', NULL, 'Beira Mar', 'Florianopolis', 'SC', '88015020', 'PRIMEIRACOMPRA', 'WEBSITE', '0000000000005', NOW() - INTERVAL '15 days', NOW() - INTERVAL '10 days'),

-- Pedidos em transito
('70000000-0000-0000-0000-000000000006', '00000000-0000-0000-0000-000000000009', 'Felipe Lima', 'felipe.lima@email.com', '11911111111', '77788899900', 'SHIPPED', 649.80, 'CREDIT_CARD', 97.47, 15.00, 'Rua Augusta', '1111', 'Cobertura', 'Consolacao', 'Sao Paulo', 'SP', '01305000', 'VERAO2024', 'INSTAGRAM', '0000000000006', NOW() - INTERVAL '5 days', NOW() - INTERVAL '2 days'),
('70000000-0000-0000-0000-000000000007', '00000000-0000-0000-0000-000000000010', 'Gabriela Ferreira', 'gabriela.ferreira@email.com', '11900000000', '88899900011', 'SHIPPED', 239.80, 'PIX', 36.00, 15.00, 'Av. Atlantica', '2000', NULL, 'Copacabana', 'Rio de Janeiro', 'RJ', '22021001', 'BEMVINDO10', 'WEBSITE', '0000000000007', NOW() - INTERVAL '4 days', NOW() - INTERVAL '1 day'),

-- Pedidos em processamento
('70000000-0000-0000-0000-000000000008', '00000000-0000-0000-0000-000000000004', 'Ana Paula Silva', 'ana.silva@email.com', '11966666666', '22233344455', 'PENDING', 199.90, 'CREDIT_CARD', 0.00, 15.00, 'Rua das Flores', '123', 'Apto 45', 'Jardim Primavera', 'Sao Paulo', 'SP', '01234567', NULL, 'WEBSITE', '0000000000008', NOW() - INTERVAL '2 days', NOW()),
('70000000-0000-0000-0000-000000000009', '00000000-0000-0000-0000-000000000005', 'Bruno Oliveira', 'bruno.oliveira@email.com', '11955555555', '33344455566', 'PENDING', 459.90, 'PIX', 69.00, 20.00, 'Rua dos Pinheiros', '456', NULL, 'Pinheiros', 'Sao Paulo', 'SP', '05422100', 'VIP20', 'MOBILE', '0000000000009', NOW() - INTERVAL '1 day', NOW()),

-- Pedidos pendentes de pagamento
('70000000-0000-0000-0000-000000000010', '00000000-0000-0000-0000-000000000006', 'Carla Mendes', 'carla.mendes@email.com', '11944444444', '44455566677', 'PENDING', 319.90, 'BOLETO', 48.00, 15.00, 'Av. Brasil', '789', 'Casa 2', 'Jardim America', 'Rio de Janeiro', 'RJ', '22041001', 'BEMVINDO10', 'WEBSITE', '0000000000010', NOW(), NOW()),
('70000000-0000-0000-0000-000000000011', '00000000-0000-0000-0000-000000000007', 'Daniel Santos', 'daniel.santos@email.com', '11933333333', '55566677788', 'PENDING', 159.90, 'PIX', 0.00, 15.00, 'Rua XV de Novembro', '321', 'Loja', 'Centro', 'Curitiba', 'PR', '80020010', NULL, 'WEBSITE', '0000000000011', NOW(), NOW()),

-- Pedidos cancelados
('70000000-0000-0000-0000-000000000012', '00000000-0000-0000-0000-000000000008', 'Elisa Costa', 'elisa.costa@email.com', '11922222222', '66677788899', 'CANCELED', 289.90, 'CREDIT_CARD', 0.00, 15.00, 'Av. Beira Mar', '555', NULL, 'Beira Mar', 'Florianopolis', 'SC', '88015020', NULL, 'WEBSITE', '0000000000012', NOW() - INTERVAL '10 days', NOW() - INTERVAL '8 days'),
('70000000-0000-0000-0000-000000000013', '00000000-0000-0000-0000-000000000009', 'Felipe Lima', 'felipe.lima@email.com', '11911111111', '77788899900', 'CANCELED', 189.90, 'BOLETO', 0.00, 15.00, 'Rua Augusta', '1111', 'Cobertura', 'Consolacao', 'Sao Paulo', 'SP', '01305000', NULL, 'FACEBOOK', '0000000000013', NOW() - INTERVAL '8 days', NOW() - INTERVAL '6 days'),

-- Pedidos com cupom de afiliado
('70000000-0000-0000-0000-000000000014', '00000000-0000-0000-0000-000000000010', 'Gabriela Ferreira', 'gabriela.ferreira@email.com', '11900000000', '88899900011', 'DELIVERED', 379.80, 'CREDIT_CARD', 57.00, 15.00, 'Av. Atlantica', '2000', NULL, 'Copacabana', 'Rio de Janeiro', 'RJ', '22021001', 'INFLUENCER15', 'INSTAGRAM', '0000000000014', NOW() - INTERVAL '40 days', NOW() - INTERVAL '35 days'),
('70000000-0000-0000-0000-000000000015', '00000000-0000-0000-0000-000000000004', 'Ana Paula Silva', 'ana.silva@email.com', '11966666666', '22233344455', 'DELIVERED', 519.80, 'PIX', 78.00, 20.00, 'Rua das Flores', '123', 'Apto 45', 'Jardim Primavera', 'Sao Paulo', 'SP', '01234567', 'INFLUENCER15', 'YOUTUBE', '0000000000015', NOW() - INTERVAL '35 days', NOW() - INTERVAL '30 days'),

-- Pedidos adicionais para historico
('70000000-0000-0000-0000-000000000016', '00000000-0000-0000-0000-000000000005', 'Bruno Oliveira', 'bruno.oliveira@email.com', '11955555555', '33344455566', 'DELIVERED', 259.90, 'CREDIT_CARD', 39.00, 15.00, 'Rua dos Pinheiros', '456', NULL, 'Pinheiros', 'Sao Paulo', 'SP', '05422100', 'BEMVINDO10', 'WEBSITE', '0000000000016', NOW() - INTERVAL '50 days', NOW() - INTERVAL '45 days'),
('70000000-0000-0000-0000-000000000017', '00000000-0000-0000-0000-000000000006', 'Carla Mendes', 'carla.mendes@email.com', '11944444444', '44455566677', 'DELIVERED', 399.90, 'PIX', 60.00, 20.00, 'Av. Brasil', '789', 'Casa 2', 'Jardim America', 'Rio de Janeiro', 'RJ', '22041001', 'VERAO2024', 'MOBILE', '0000000000017', NOW() - INTERVAL '45 days', NOW() - INTERVAL '40 days'),
('70000000-0000-0000-0000-000000000018', '00000000-0000-0000-0000-000000000007', 'Daniel Santos', 'daniel.santos@email.com', '11933333333', '55566677788', 'SHIPPED', 329.90, 'CREDIT_CARD', 49.50, 15.00, 'Rua XV de Novembro', '321', 'Loja', 'Centro', 'Curitiba', 'PR', '80020010', 'VERAO2024', 'WEBSITE', '0000000000018', NOW() - INTERVAL '3 days', NOW()),
('70000000-0000-0000-0000-000000000019', '00000000-0000-0000-0000-000000000008', 'Elisa Costa', 'elisa.costa@email.com', '11922222222', '66677788899', 'DELIVERED', 189.90, 'BOLETO', 0.00, 15.00, 'Av. Beira Mar', '555', NULL, 'Beira Mar', 'Florianopolis', 'SC', '88015020', NULL, 'WEBSITE', '0000000000019', NOW() - INTERVAL '55 days', NOW() - INTERVAL '50 days'),
('70000000-0000-0000-0000-000000000020', '00000000-0000-0000-0000-000000000009', 'Felipe Lima', 'felipe.lima@email.com', '11911111111', '77788899900', 'DELIVERED', 479.80, 'PIX', 72.00, 20.00, 'Rua Augusta', '1111', 'Cobertura', 'Consolacao', 'Sao Paulo', 'SP', '01305000', 'VERAO2024', 'INSTAGRAM', '0000000000020', NOW() - INTERVAL '60 days', NOW() - INTERVAL '55 days');

-- ============================================================
-- ORDER ITEMS (itens dos pedidos)
-- ============================================================
INSERT INTO order_items (id, order_id, product_id, variant_id, product_name, product_sku, quantity, unit_price, total_price, discount) VALUES
-- Pedido 1 - Ana Paula - Vestido + Blusa
('80000000-0000-0000-0000-000000000001', '70000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000002', 'Vestido Midi Floral', 'VMF-M', 1, 189.90, 189.90, 19.00),
('80000000-0000-0000-0000-000000000002', '70000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000004', '40000000-0000-0000-0000-000000000011', 'Blusa Cropped Renda', 'BCR-M', 2, 89.90, 179.80, 18.00),

-- Pedido 2 - Bruno - Tenis
('80000000-0000-0000-0000-000000000003', '70000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000008', '40000000-0000-0000-0000-000000000019', 'Tenis Casual Branco', 'TCB-38', 1, 199.90, 199.90, 0.00),

-- Pedido 3 - Carla - Vestido Longo + Colar
('80000000-0000-0000-0000-000000000004', '70000000-0000-0000-0000-000000000003', '30000000-0000-0000-0000-000000000002', '40000000-0000-0000-0000-000000000005', 'Vestido Longo Cetim', 'VLC-V-M', 1, 459.90, 459.90, 69.00),

-- Pedido 4 - Daniel - Saia Plissada
('80000000-0000-0000-0000-000000000005', '70000000-0000-0000-0000-000000000004', '30000000-0000-0000-0000-000000000016', '40000000-0000-0000-0000-000000000028', 'Saia Midi Plissada', 'SMP-M', 1, 159.90, 159.90, 0.00),

-- Pedido 5 - Elisa - Bolsa + Acessorios
('80000000-0000-0000-0000-000000000006', '70000000-0000-0000-0000-000000000005', '30000000-0000-0000-0000-000000000010', '40000000-0000-0000-0000-000000000023', 'Bolsa Tote Couro Marrom', 'BTC-MR', 1, 399.90, 399.90, 60.00),

-- Pedidos subsequentes
('80000000-0000-0000-0000-000000000007', '70000000-0000-0000-0000-000000000006', '30000000-0000-0000-0000-000000000019', '40000000-0000-0000-0000-000000000037', 'Vestido Plus Size Elegante', 'VPS-48', 1, 229.90, 229.90, 34.50),
('80000000-0000-0000-0000-000000000008', '70000000-0000-0000-0000-000000000006', '30000000-0000-0000-0000-000000000014', '40000000-0000-0000-0000-000000000026', 'Brinco Argola Dourada', 'BA-DOR', 2, 79.90, 159.80, 24.00),
('80000000-0000-0000-0000-000000000009', '70000000-0000-0000-0000-000000000007', '30000000-0000-0000-0000-000000000003', '40000000-0000-0000-0000-000000000008', 'Vestido Curto Rodado', 'VCR-PRT', 1, 129.90, 129.90, 19.50),
('80000000-0000-0000-0000-000000000010', '70000000-0000-0000-0000-000000000007', '30000000-0000-0000-0000-000000000015', '40000000-0000-0000-0000-000000000025', 'Pulseira Charm Rosas', 'CC-PR', 1, 89.90, 89.90, 13.50),
('80000000-0000-0000-0000-000000000011', '70000000-0000-0000-0000-000000000008', '30000000-0000-0000-0000-000000000018', '40000000-0000-0000-0000-000000000034', 'Legging Fitness Estampada', 'LF-M', 1, 139.90, 139.90, 0.00),
('80000000-0000-0000-0000-000000000012', '70000000-0000-0000-0000-000000000009', '30000000-0000-0000-0000-000000000002', '40000000-0000-0000-0000-000000000004', 'Vestido Longo Cetim', 'VLC-V-P', 1, 459.90, 459.90, 69.00),
('80000000-0000-0000-0000-000000000013', '70000000-0000-0000-0000-000000000014', '30000000-0000-0000-0000-000000000011', '40000000-0000-0000-0000-000000000024', 'Clutch Festa Dourada', 'CF-DOR', 2, 189.90, 379.80, 57.00),
('80000000-0000-0000-0000-000000000014', '70000000-0000-0000-0000-000000000015', '30000000-0000-0000-0000-000000000007', '40000000-0000-0000-0000-000000000021', 'Sapatilha Salto Alto Vermelho', 'SSA-35', 1, 259.90, 259.90, 39.00),
('80000000-0000-0000-0000-000000000015', '70000000-0000-0000-0000-000000000015', '30000000-0000-0000-0000-000000000017', '40000000-0000-0000-0000-000000000031', 'Shorts Jeans Destroyed', 'SJD-38', 1, 109.90, 109.90, 16.50),
('80000000-0000-0000-0000-000000000016', '70000000-0000-0000-0000-000000000016', '30000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000003', 'Vestido Midi Floral', 'VMF-G', 1, 189.90, 189.90, 19.00),
('80000000-0000-0000-0000-000000000017', '70000000-0000-0000-0000-000000000017', '30000000-0000-0000-0000-000000000013', '40000000-0000-0000-0000-000000000025', 'Colar Coracao Prata', 'CC-PR', 2, 129.90, 259.80, 39.00),
('80000000-0000-0000-0000-000000000018', '70000000-0000-0000-0000-000000000018', '30000000-0000-0000-0000-000000000006', '40000000-0000-0000-0000-000000000012', 'Blusa Social Manga Longa', 'BCR-G', 1, 149.90, 149.90, 22.50),
('80000000-0000-0000-0000-000000000019', '70000000-0000-0000-0000-000000000019', '30000000-0000-0000-0000-000000000004', '40000000-0000-0000-0000-000000000010', 'Blusa Cropped Renda', 'BCR-P', 1, 89.90, 89.90, 0.00),
('80000000-0000-0000-0000-000000000020', '70000000-0000-0000-0000-000000000020', '30000000-0000-0000-0000-000000000020', '40000000-0000-0000-0000-000000000039', 'Vestido Infantil Princesa', 'VIP-6', 2, 119.90, 239.80, 36.00);

-- ============================================================
-- COUPON USAGES (historico de uso de cupons)
-- ============================================================
INSERT INTO coupon_usages (id, coupon_id, user_id, order_id, used_at) VALUES
('90000000-0000-0000-0000-000000000001', '50000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000004', '70000000-0000-0000-0000-000000000001', NOW() - INTERVAL '30 days'),
('90000000-0000-0000-0000-000000000002', '50000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000006', '70000000-0000-0000-0000-000000000003', NOW() - INTERVAL '20 days'),
('90000000-0000-0000-0000-000000000003', '50000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000008', '70000000-0000-0000-0000-000000000005', NOW() - INTERVAL '15 days'),
('90000000-0000-0000-0000-000000000004', '50000000-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000000009', '70000000-0000-0000-0000-000000000009', NOW() - INTERVAL '1 day'),
('90000000-0000-0000-0000-000000000005', '50000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000005', '70000000-0000-0000-0000-000000000016', NOW() - INTERVAL '50 days'),
('90000000-0000-0000-0000-000000000006', '50000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000006', '70000000-0000-0000-0000-000000000017', NOW() - INTERVAL '45 days'),
('90000000-0000-0000-0000-000000000007', '50000000-0000-0000-0000-000000000007', '00000000-0000-0000-0000-000000000010', '70000000-0000-0000-0000-000000000014', NOW() - INTERVAL '40 days'),
('90000000-0000-0000-0000-000000000008', '50000000-0000-0000-0000-000000000007', '00000000-0000-0000-0000-000000000004', '70000000-0000-0000-0000-000000000015', NOW() - INTERVAL '35 days'),
('90000000-0000-0000-0000-000000000009', '50000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000007', '70000000-0000-0000-0000-000000000018', NOW() - INTERVAL '3 days'),
('90000000-0000-0000-0000-000000000010', '50000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000009', '70000000-0000-0000-0000-000000000020', NOW() - INTERVAL '60 days');

-- ============================================================
-- AFFILIATE COMMISSIONS (comissoes dos afiliados)
-- ============================================================
INSERT INTO affiliate_commissions (id, affiliate_id, order_id, value, status, available_at, paid_at, created_at, updated_at) VALUES
('a0000000-0000-0000-0000-000000000001', '60000000-0000-0000-0000-000000000001', '70000000-0000-0000-0000-000000000014', 45.58, 'PAID', NOW() - INTERVAL '35 days', NOW() - INTERVAL '10 days', NOW() - INTERVAL '40 days', NOW()),
('a0000000-0000-0000-0000-000000000002', '60000000-0000-0000-0000-000000000002', '70000000-0000-0000-0000-000000000015', 62.38, 'PAID', NOW() - INTERVAL '30 days', NOW() - INTERVAL '5 days', NOW() - INTERVAL '35 days', NOW()),
('a0000000-0000-0000-0000-000000000003', '60000000-0000-0000-0000-000000000006', '70000000-0000-0000-0000-000000000001', 50.38, 'PAID', NOW() - INTERVAL '25 days', NOW() - INTERVAL '5 days', NOW() - INTERVAL '30 days', NOW()),
('a0000000-0000-0000-0000-000000000004', '60000000-0000-0000-0000-000000000007', '70000000-0000-0000-0000-000000000002', 43.49, 'AVAILABLE', NOW() - INTERVAL '20 days', NULL, NOW() - INTERVAL '25 days', NOW()),
('a0000000-0000-0000-0000-000000000005', '60000000-0000-0000-0000-000000000008', '70000000-0000-0000-0000-000000000003', 65.98, 'AVAILABLE', NOW() - INTERVAL '15 days', NULL, NOW() - INTERVAL '20 days', NOW()),
('a0000000-0000-0000-0000-000000000006', '60000000-0000-0000-0000-000000000009', '70000000-0000-0000-0000-000000000018', 39.59, 'PENDING', NOW() + INTERVAL '15 days', NULL, NOW() - INTERVAL '3 days', NOW()),
('a0000000-0000-0000-0000-000000000007', '60000000-0000-0000-0000-000000000003', '70000000-0000-0000-0000-000000000017', 48.00, 'PAID', NOW() - INTERVAL '40 days', NOW() - INTERVAL '15 days', NOW() - INTERVAL '45 days', NOW()),
('a0000000-0000-0000-0000-000000000008', '60000000-0000-0000-0000-000000000004', '70000000-0000-0000-0000-000000000020', 57.58, 'PAID', NOW() - INTERVAL '55 days', NOW() - INTERVAL '30 days', NOW() - INTERVAL '60 days', NOW()),
('a0000000-0000-0000-0000-000000000009', '60000000-0000-0000-0000-000000000005', '70000000-0000-0000-0000-000000000006', 77.98, 'PENDING', NOW() + INTERVAL '10 days', NULL, NOW() - INTERVAL '5 days', NOW()),
('a0000000-0000-0000-0000-000000000010', '60000000-0000-0000-0000-000000000010', '70000000-0000-0000-0000-000000000007', 28.79, 'AVAILABLE', NOW() - INTERVAL '10 days', NULL, NOW() - INTERVAL '15 days', NOW());

-- ============================================================
-- REVIEWS (15 avaliacoes)
-- Inclui todos os campos do schema: reply, user_email, product_sku, is_anonymous
-- ============================================================
INSERT INTO reviews (id, product_id, user_id, order_id, rating, comment, status, user_name, user_email, product_name, product_sku, is_anonymous, active, created_at) VALUES
('b0000000-0000-0000-0000-000000000001', '30000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000004', '70000000-0000-0000-0000-000000000001', 5, 'Vestido lindo! Tecido de qualidade e acabamento perfeito. Chegou antes do prazo.', 'APPROVED', 'Ana Paula Silva', 'ana.silva@email.com', 'Vestido Midi Floral', 'VMF-M', false, true, NOW() - INTERVAL '25 days'),
('b0000000-0000-0000-0000-000000000002', '30000000-0000-0000-0000-000000000008', '00000000-0000-0000-0000-000000000005', '70000000-0000-0000-0000-000000000002', 4, 'Tenis muito confortavel, mas demorou um pouco para chegar. Recomendo!', 'APPROVED', 'Bruno Oliveira', 'bruno.oliveira@email.com', 'Tenis Casual Branco', 'TCB-38', false, true, NOW() - INTERVAL '18 days'),
('b0000000-0000-0000-0000-000000000003', '30000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000006', '70000000-0000-0000-0000-000000000003', 5, 'Vestido perfeito para festas! Recebi varios elogios. Comprarei novamente!', 'APPROVED', 'Carla Mendes', 'carla.mendes@email.com', 'Vestido Longo Cetim', 'VLC-V-M', false, true, NOW() - INTERVAL '14 days'),
('b0000000-0000-0000-0000-000000000004', '30000000-0000-0000-0000-000000000016', '00000000-0000-0000-0000-000000000007', '70000000-0000-0000-0000-000000000004', 4, 'Saia de otima qualidade, tecido encorpado. Tamanho fiel.', 'APPROVED', 'Daniel Santos', 'daniel.santos@email.com', 'Saia Midi Plissada', 'SMP-M', false, true, NOW() - INTERVAL '11 days'),
('b0000000-0000-0000-0000-000000000005', '30000000-0000-0000-0000-000000000010', '00000000-0000-0000-0000-000000000008', '70000000-0000-0000-0000-000000000005', 5, 'Bolsa de couro legítimo! Acabamento impecavel. Vale cada centavo.', 'APPROVED', 'Elisa Costa', 'elisa.costa@email.com', 'Bolsa Tote Couro Marrom', 'BTC-MR', false, true, NOW() - INTERVAL '9 days'),
('b0000000-0000-0000-0000-000000000006', '30000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000004', '70000000-0000-0000-0000-000000000001', 5, 'Blusa cropped perfeita! Renda de boa qualidade, nao coça.', 'APPROVED', 'Ana Paula Silva', 'ana.silva@email.com', 'Blusa Cropped Renda', 'BCR-M', false, true, NOW() - INTERVAL '24 days'),
('b0000000-0000-0000-0000-000000000007', '30000000-0000-0000-0000-000000000007', '00000000-0000-0000-0000-000000000004', '70000000-0000-0000-0000-000000000015', 4, 'Salto alto lindo! Confortavel para usar a noite inteira.', 'APPROVED', 'Ana Paula Silva', 'ana.silva@email.com', 'Sapatilha Salto Alto Vermelho', 'SSA-35', false, true, NOW() - INTERVAL '28 days'),
('b0000000-0000-0000-0000-000000000008', '30000000-0000-0000-0000-000000000014', '00000000-0000-0000-0000-000000000006', '70000000-0000-0000-0000-000000000006', 5, 'Brinco lindo, brilha muito! Acabamento perfeito.', 'APPROVED', 'Carla Mendes', 'carla.mendes@email.com', 'Brinco Argola Dourada', 'BA-DOR', false, true, NOW() - INTERVAL '6 days'),
('b0000000-0000-0000-0000-000000000009', '30000000-0000-0000-0000-000000000017', '00000000-0000-0000-0000-000000000004', '70000000-0000-0000-0000-000000000015', 4, 'Shorts jeans confortavel e com caimento perfeito!', 'APPROVED', 'Ana Paula Silva', 'ana.silva@email.com', 'Shorts Jeans Destroyed', 'SJD-38', false, true, NOW() - INTERVAL '26 days'),
('b0000000-0000-0000-0000-000000000010', '30000000-0000-0000-0000-000000000013', '00000000-0000-0000-0000-000000000009', '70000000-0000-0000-0000-000000000017', 5, 'Colar delicado e elegante. Parece mais caro do que foi!', 'APPROVED', 'Felipe Lima', 'felipe.lima@email.com', 'Colar Coracao Prata', 'CC-PR', false, true, NOW() - INTERVAL '42 days'),
('b0000000-0000-0000-0000-000000000011', '30000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000007', '70000000-0000-0000-0000-000000000007', 3, 'Vestido bonito mas o tecido poderia ser melhor. Pelo preco esta ok.', 'APPROVED', 'Daniel Santos', 'daniel.santos@email.com', 'Vestido Curto Rodado', 'VCR-ROS', false, true, NOW() - INTERVAL '1 day'),
('b0000000-0000-0000-0000-000000000012', '30000000-0000-0000-0000-000000000018', '00000000-0000-0000-0000-000000000008', '70000000-0000-0000-0000-000000000008', 5, 'Legging com otima compressao! Ideal para academia.', 'APPROVED', 'Elisa Costa', 'elisa.costa@email.com', 'Legging Fitness Estampada', 'LF-M', false, true, NOW() - INTERVAL '4 days'),
('b0000000-0000-0000-0000-000000000013', '30000000-0000-0000-0000-000000000019', '00000000-0000-0000-0000-000000000006', '70000000-0000-0000-0000-000000000006', 5, 'Vestido plus size elegante! Tecido de qualidade, veste super bem.', 'APPROVED', 'Carla Mendes', 'carla.mendes@email.com', 'Vestido Plus Size Elegante', 'VPS-48', false, true, NOW() - INTERVAL '3 days'),
('b0000000-0000-0000-0000-000000000014', '30000000-0000-0000-0000-000000000011', '00000000-0000-0000-0000-000000000010', '70000000-0000-0000-0000-000000000014', 4, 'Clutch perfeita para festas! Cabe tudo que preciso.', 'APPROVED', 'Gabriela Ferreira', 'gabriela.ferreira@email.com', 'Clutch Festa Dourada', 'CF-DOR', false, true, NOW() - INTERVAL '32 days'),
('b0000000-0000-0000-0000-000000000015', '30000000-0000-0000-0000-000000000020', '00000000-0000-0000-0000-000000000009', '70000000-0000-0000-0000-000000000020', 5, 'Minha filha amou o vestido! Lindo e bem feito.', 'APPROVED', 'Felipe Lima', 'felipe.lima@email.com', 'Vestido Infantil Princesa', 'VIP-8', false, true, NOW() - INTERVAL '50 days');

-- ============================================================
-- UPDATE PASSWORDS (BCrypt hash for "123456")
-- ============================================================
-- Atualizar todas as senhas para o hash BCrypt de "123456"
UPDATE users SET password = '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS' WHERE password IS NULL OR password = '';
UPDATE users SET password = '$2a$10$5xwKsreU/JMnJyFwjgzxyejJ6A.VX8vTgVI2OOW38idWlImdB7bZS';

-- ============================================================
-- ANALYTICS EVENTS (Simulacao de trafego para o Dashboard)
-- ============================================================
INSERT INTO analytics_events (id, event_type, product_id, variant_id, session_id, device_type, browser, country, state, city, metadata, created_at) VALUES
-- Blusa Social Manga Longa U
(gen_random_uuid(), 'VIEW', '30000000-0000-0000-0000-000000000006', '40000000-0000-0000-0000-000000000042', 'sess-1', 'desktop', 'Chrome', 'Brasil', 'SP', 'Sao Paulo', '{"label": "Blusa Social Manga Longa U", "value": 149.9}', NOW()),
(gen_random_uuid(), 'VIEW', '30000000-0000-0000-0000-000000000006', '40000000-0000-0000-0000-000000000042', 'sess-2', 'mobile', 'Safari', 'Brasil', 'RJ', 'Rio', '{"label": "Blusa Social Manga Longa U", "value": 149.9}', NOW()),
-- Sandalia Rasteira Couro 37
(gen_random_uuid(), 'VIEW', '30000000-0000-0000-0000-000000000009', '40000000-0000-0000-0000-000000000043', 'sess-3', 'desktop', 'Firefox', 'Brasil', 'MG', 'BH', '{"label": "Sandalia Rasteira Couro 37", "value": 79.9}', NOW()),
-- Mochila Casual Preta U
(gen_random_uuid(), 'VIEW', '30000000-0000-0000-0000-000000000012', '40000000-0000-0000-0000-000000000044', 'sess-4', 'desktop', 'Chrome', 'Brasil', 'PR', 'Curitiba', '{"label": "Mochila Casual Preta U", "value": 169.9}', NOW()),
-- Pulseira Charm Rosas U
(gen_random_uuid(), 'VIEW', '30000000-0000-0000-0000-000000000015', '40000000-0000-0000-0000-000000000045', 'sess-5', 'mobile', 'Chrome', 'Brasil', 'SC', 'Floripa', '{"label": "Pulseira Charm Rosas U", "value": 59.9}', NOW()),
-- Vestido Midi Floral G (Para manter compatibilidade)
(gen_random_uuid(), 'VIEW', '30000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000003', 'sess-6', 'desktop', 'Chrome', 'Brasil', 'SP', 'Sao Paulo', '{"label": "Vestido Midi Floral G", "value": 189.9}', NOW());

-- ============================================================
-- SUMMARY
-- ============================================================
-- Users: 15 (1 admin, 2 staff, 12 customers)
-- Categories: 10
-- Products: 20
-- Product Variants: 45 (cores e tamanhos)
-- Orders: 20 (fixed schema)
-- Analytics Events: 6 (simulated)
-- Order Items: 20
-- Coupons: 10
-- Coupon Usages: 10
-- Affiliates: 10 (all approved)
-- Affiliate Commissions: 10
-- Reviews: 15
-- User Addresses: 12
-- 
-- All passwords: 123456
-- ============================================================
