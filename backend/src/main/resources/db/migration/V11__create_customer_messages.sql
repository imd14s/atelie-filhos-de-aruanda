-- V11__create_customer_messages.sql
-- Criar a tabela customer_messages para o módulo de CRM/Mensagens do Dashboard

CREATE TABLE IF NOT EXISTS customer_messages (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    subject VARCHAR(255) NOT NULL,
    message TEXT NOT NULL,
    reply TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    replied_at TIMESTAMP,
    replied BOOLEAN NOT NULL DEFAULT FALSE
);
