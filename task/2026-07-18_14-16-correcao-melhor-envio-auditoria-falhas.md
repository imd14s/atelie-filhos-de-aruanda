# Correção de Falhas na Integração Melhor Envio (Auditoria)

**Data de Criação:** 2026-07-18 14:16
**Agente:** OpenCode

## Objetivo

Corrigir as 11 falhas identificadas na auditoria comparativa entre a documentação oficial da API Melhor Envio e a implementação atual do código. As falhas vão desde comportamento crítico em produção (webhooks mudos, cancelamento rejeitado) até violações de contrato de payload (cotação incorreta, base URL errada).

## Arquivos a Modificar

| # | Arquivo | Correção |
|---|---------|----------|
| 1 | `backend/.../api/webhook/MelhorEnvioWebhookController.java` | HMAC de hex para base64 |
| 2 | `backend/.../application/service/webhook/MelhorEnvioWebhookService.java` | Event names: `order.*` prefix |
| 3 | `backend/.../application/service/shipping/MelhorEnvioAuthService.java` | Base URL: `www.` → sem `www.` |
| 4 | `backend/.../application/service/shipping/MelhorEnvioAdminService.java` | Cancel: `reason_id` sempre 2 |
| 5 | `backend/.../infrastructure/service/shipping/MelhorEnvioDriver.java` | Calculate: `products` = itens individuais, não volumes consolidados |
| 6 | `backend/.../infrastructure/shipping/melhorenvio/MelhorEnvioClient.java` | Add `listOrders()` endpoint |

## Especificação Técnica Passo a Passo

### 1. Webhook Event Names — CRÍTICO

**Problema:** Código espera `tracking_updated`, `label_generated`, `label_canceled`. API envia `order.created`, `order.generated`, `order.released`, `order.posted`, `order.delivered`, `order.cancelled`, `order.undelivered`, `order.suspended`, `order.paused`.

**Correção em `MelhorEnvioWebhookService.java`:**
- Substituir switch-case para mapear eventos `order.*`:
  - `order.created` → cria tracking (se houver)
  - `order.generated` → tracking disponível
  - `order.released` → pago
  - `order.posted` → SHIPPED
  - `order.delivered` → DELIVERED
  - `order.cancelled` → CANCELED
  - `order.undelivered` → problema na entrega
  - demais → log INFO

### 2. HMAC Signature — CRÍTICO

**Problema:** Código converte HMAC-SHA256 para hex string. API envia base64.

**Correção em `MelhorEnvioWebhookController.java`:**
- Substituir `bytesToHex(computed)` por `Base64.getEncoder().encodeToString(computed)`
- O header `X-ME-Signature` contém base64

### 3. Base URL Production — CRÍTICO

**Problema:** `https://www.melhorenvio.com.br` (com `www.`)

**Correção em `MelhorEnvioAuthService.java`:** `return "https://melhorenvio.com.br"` (sem `www.`)

### 4. Cancel Reason ID — CRÍTICO

**Problema:** `resolveCancelReasonId()` retorna IDs variáveis (1-5). API exige sempre `reason_id=2`.

**Correção em `MelhorEnvioAdminService.java`:**
- Substituir `int reasonId = resolveCancelReasonId(description)` por `int reasonId = 2`
- Remover o mapa `CANCEL_REASONS` e o método `resolveCancelReasonId()`

### 5. Calculate Payload — ALTO

**Problema:** O driver consolida múltiplos produtos em volumes e envia como `products`. A API espera itens individuais no modo `products`.

**Correção em `MelhorEnvioDriver.java`:**
- No `executeCalculate()`, enviar `products` como lista de itens individuais (cada produto com suas dimensões, peso, quantidade).
- Remover a consolidação em volumes para o cálculo.
- Usar o parâmetro `volumes` apenas se explicitamente necessário (modo pacotes).

### 6. List Orders Endpoint — ALTO

**Correção em `MelhorEnvioClient.java`:**
- Adicionar método `listOrders(String baseUrl, String token, String status)` → `GET /api/v2/me/orders?status={status}`
- Retornar `List<Map<String, Object>>`

## Critérios de Aceitação

1. Webhook processa corretamente eventos `order.delivered`, `order.cancelled`, `order.posted`, `order.generated`
2. HMAC validation aceita assinatura base64
3. Produção usa URL sem `www.`
4. Cancelamento envia `reason_id: 2`
5. Cotação envia produtos individuais (não volumes consolidados)
6. Testes DDT do Melhor Envio continuam passando
7. `./scripts/backend.sh` passa sem erros
