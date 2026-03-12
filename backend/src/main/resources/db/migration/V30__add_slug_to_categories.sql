-- V30__add_slug_to_categories.sql
-- Adiciona coluna slug à tabela categories para suportar URLs amigáveis e contrato da API

ALTER TABLE categories ADD COLUMN slug VARCHAR(255);

-- Gerar slugs iniciais para categorias existentes
UPDATE categories 
SET slug = LOWER(
    REGEXP_REPLACE(
        REGEXP_REPLACE(
            REGEXP_REPLACE(name, '[^a-zA-Z0-9\s]', '', 'g'), 
            '\s+', '-', 'g'
        ),
        '-+', '-', 'g'
    )
);

-- Fallback para garantir que nenhum slug fique vazio
UPDATE categories SET slug = LEFT(id::text, 8) WHERE slug IS NULL OR slug = '';

ALTER TABLE categories ALTER COLUMN slug SET NOT NULL;
ALTER TABLE categories ADD CONSTRAINT ux_categories_slug UNIQUE (slug);
CREATE INDEX idx_categories_slug ON categories(slug);
