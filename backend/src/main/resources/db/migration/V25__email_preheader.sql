-- Texto de prévia (preheader) escrito pelo admin nos modelos e campanhas de e-mail.
-- Vazio = texto automático extraído do corpo (comportamento anterior).
ALTER TABLE email_templates ADD COLUMN IF NOT EXISTS preheader VARCHAR(200);
ALTER TABLE email_campaigns ADD COLUMN IF NOT EXISTS preheader VARCHAR(200);
ALTER TABLE email_queue ADD COLUMN IF NOT EXISTS preheader VARCHAR(200);
