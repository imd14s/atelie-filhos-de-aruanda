-- V66__backfill_affiliate_name_email_and_enforce_not_null.sql
-- V53 adicionou affiliates.name e affiliates.email como NULLABLE para não
-- quebrar registros existentes, mas a entidade AffiliateEntity declara
-- @Column(nullable = false). Como AffiliateServiceImpl:163,167 popula esses
-- campos a partir do request em novas criações, podemos:
--   1. Backfill de registros antigos copiando user.name/user.email.
--   2. Aplicar NOT NULL nas colunas para alinhar com a entidade.

UPDATE affiliates a
SET name = COALESCE(a.name, u.name)
FROM users u
WHERE a.user_id = u.id AND a.name IS NULL;

UPDATE affiliates a
SET email = COALESCE(a.email, u.email)
FROM users u
WHERE a.user_id = u.id AND a.email IS NULL;

ALTER TABLE affiliates ALTER COLUMN name SET NOT NULL;
ALTER TABLE affiliates ALTER COLUMN email SET NOT NULL;
