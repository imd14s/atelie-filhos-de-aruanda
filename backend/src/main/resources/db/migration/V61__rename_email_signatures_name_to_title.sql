-- V61__rename_email_signatures_name_to_title.sql
-- Alinha o schema com a entidade JPA EmailSignatureEntity, que mapeia
-- @Column(name = "title", nullable = false) private String name.
--
-- A coluna `name` foi criada em V1 antes do refactor que renomeou o field
-- Java para `name` mas redefiniu a coluna como `title`. Em dev com
-- ddl-auto=update, o Hibernate criou silenciosamente a coluna `title` e
-- deixou a `name` NOT NULL vazia, causando 409 (NOT NULL violation) ao
-- tentar inserir novas assinaturas.
--
-- Esta migration:
--   1. Cria a coluna `title` se ainda não existir (caso o ambiente não
--      tenha rodado com ddl-auto=update).
--   2. Copia o conteúdo de `name` para `title` para registros existentes.
--   3. Remove a coluna legada `name`.
--   4. Garante NOT NULL em `title`.

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'email_signatures' AND column_name = 'title'
    ) THEN
        ALTER TABLE email_signatures ADD COLUMN title VARCHAR(255);
    END IF;
END $$;

UPDATE email_signatures
SET title = COALESCE(title, name)
WHERE title IS NULL;

ALTER TABLE email_signatures ALTER COLUMN title SET NOT NULL;

ALTER TABLE email_signatures DROP COLUMN IF EXISTS name;
