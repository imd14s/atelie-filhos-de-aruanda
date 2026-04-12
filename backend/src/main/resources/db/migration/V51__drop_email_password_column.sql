-- V51__drop_email_password_column.sql
-- Segurança: Removendo a coluna de senha de e-mail do banco de dados.
-- A partir de agora, a senha deve ser configurada exclusivamente via variável de ambiente (SPRING_MAIL_PASSWORD).

ALTER TABLE email_configs DROP COLUMN IF EXISTS mail_password;
