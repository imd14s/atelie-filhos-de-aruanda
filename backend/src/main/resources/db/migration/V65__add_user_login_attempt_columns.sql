-- V65__add_user_login_attempt_columns.sql
-- A entidade UserEntity mapeia 4 colunas anti-brute-force que NUNCA foram
-- criadas via migration (V1__init_schema.sql não as inclui). Em dev com
-- ddl-auto=update, o Hibernate criou-as automaticamente; em prod com
-- ddl-auto=validate, a inicialização falha.
--
-- Os campos são lidos por AuthService:455-458 (bloqueio após 10 tentativas
-- de login falhadas). Sem essas colunas, a feature não funciona em prod.

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS verification_code_attempts INTEGER DEFAULT 0,
    ADD COLUMN IF NOT EXISTS verification_code_locked_until TIMESTAMP,
    ADD COLUMN IF NOT EXISTS login_attempts INTEGER DEFAULT 0,
    ADD COLUMN IF NOT EXISTS login_locked_until TIMESTAMP;
