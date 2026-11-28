-- Adiciona telefone do usuário que originou o log de auditoria (para contato em erros de sistema)
ALTER TABLE public.audit_logs ADD COLUMN IF NOT EXISTS performed_by_user_phone character varying(50);