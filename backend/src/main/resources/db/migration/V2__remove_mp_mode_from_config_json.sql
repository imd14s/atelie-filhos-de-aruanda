-- V2: Remover chave "mode" do config_json de MERCADO_PAGO.
-- A partir desta versão, mode/credenciais do MP são lidos exclusivamente
-- do .env (app.mercadopago.mode). O config_json passa a conter apenas
-- configurações operacionais editáveis pelo admin (methods, webhooks, etc.).

UPDATE service_provider_configs
SET config_json = (config_json::jsonb - 'mode')::json
WHERE provider_id IN (
    SELECT id FROM service_providers WHERE code = 'MERCADO_PAGO'
);
