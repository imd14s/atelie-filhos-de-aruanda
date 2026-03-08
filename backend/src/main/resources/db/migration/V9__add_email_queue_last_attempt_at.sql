-- Migration para adicionar a coluna last_attempt_at na tabela email_queue
ALTER TABLE email_queue ADD COLUMN last_attempt_at TIMESTAMP;
