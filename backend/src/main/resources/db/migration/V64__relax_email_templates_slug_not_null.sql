-- V64__relax_email_templates_slug_not_null.sql
-- A coluna email_templates.slug foi criada em V1 como VARCHAR(100) NOT NULL UNIQUE,
-- mas a entidade EmailTemplateEntity nunca mapeou esse campo. Como resultado,
-- INSERTs via JPA falham com NOT NULL violation. O único uso real de slug é
-- a linha inserida diretamente pela V41 (template 'BLOG_COMMENT_REPLY').
--
-- A entidade foi atualizada para mapear `slug` (opcional, unique). Esta
-- migration relaxa o NOT NULL para permitir criação de novos templates via
-- UI/JPA sem exigir slug. O UNIQUE é mantido para o caso de lookup.

ALTER TABLE email_templates ALTER COLUMN slug DROP NOT NULL;
