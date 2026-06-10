-- Fase 4 Tarefa 2: credenciais e parâmetros do provedor de IA (Vertex AI) guardados no DB.
-- Permite rotacionar o service account a cada 30 dias pela UI, sem mexer no .env nem reiniciar a API.
-- O service_account_json fica CRIPTOGRAFADO em repouso (EncryptionUtility); nunca é retornado ao frontend.

ALTER TABLE public.configuracoes_ia
    ADD COLUMN IF NOT EXISTS provider character varying(32) NOT NULL DEFAULT 'aistudio',
    ADD COLUMN IF NOT EXISTS project_id character varying(255),
    ADD COLUMN IF NOT EXISTS location character varying(64),
    ADD COLUMN IF NOT EXISTS model character varying(128),
    ADD COLUMN IF NOT EXISTS service_account_json_enc text;
