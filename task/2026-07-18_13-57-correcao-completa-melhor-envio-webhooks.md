# Correção Completa Integração Melhor Envio + Webhooks

**Data de Criação:** 2026-07-18
**Agente:** OpenCode

---

## Objetivo

Corrigir todas as falhas identificadas na auditoria da integração Melhor Envio vs documentação oficial, e implementar webhooks para notificações de status de etiqueta em tempo real.

## Fases

### Fase 1 — 🔴 Correções Críticas

| ID | Descrição | Arquivos |
|----|-----------|----------|
| C1 | Separar fluxos automático/manual em `automateShipping()` — adicionar parâmetro `boolean isAutomatic` | `ShippingAutomationService.java`, `OrderService.java` |
| C2 | Tratar `shippingServiceId=null` no `quote()` — fallback hash determinístico quando API retorna `id=null` | `MelhorEnvioDriver.java`, `ShippingService.java` |
| C3 | Migrar para `custom_price`/`custom_delivery_time` no response do calculate | `MelhorEnvioDriver.java` |
| C4 | Implementar `options.dce.key` no payload do carrinho (obrigatório desde 06/04/2026) | `MelhorEnvioGatewayAdapter.java` |

### Fase 2 — 🟠 Correções Altas

| ID | Descrição | Arquivos |
|----|-----------|----------|
| A1 | Suporte a sandbox via `mode` do `application.yml` | `MelhorEnvioAuthService.java` |
| A2 | Propagar exceções para UI (remover `catch` genérico silencioso) | `ShippingAutomationService.java`, `OrderService.java`, `AdminOrderController.java` |
| A3 | Segurança: token Bearer via variável de ambiente do processo curl (não em cmdline) | `MelhorEnvioClient.java` |
| A4 | Particionar volumes por transportadora (Correios/J&T/Loggi não aceitam múltiplos) | `MelhorEnvioGatewayAdapter.java` |
| A5 | `tags.url` null em vez de string vazia | `MelhorEnvioGatewayAdapter.java` |
| A6 | Extrair builder de payload compartilhado entre GatewayAdapter e Driver | `MelhorEnvioGatewayAdapter.java`, `MelhorEnvioDriver.java` (novo utilitário) |

### Fase 3 — 🟡 Correções Médias

| ID | Descrição | Arquivos |
|----|-----------|----------|
| M1 | Enviar `services` no calculate | `MelhorEnvioDriver.java` |
| M2 | Adicionar `options.receipt`/`own_hand` no calculate | `MelhorEnvioDriver.java` |
| M3 | Adicionar `@Transactional` em `automateShipping()` | `ShippingAutomationService.java` |
| M4 | Fallback CEP do seller via `application.yml` | `ShippingAutomationService.java` |
| M5 | Validar entrada do `saveSellerConfig()` | `AdminOrderController.java` |
| M6 | Persistir tracking code após reverse logistics | `ReverseLogisticsService.java` |
| M7 | Mapear motivos de cancelamento (reason_id) | `MelhorEnvioAdminService.java` |
| M8 | Remover prefixo `[DEBUG]` dos logs de produção | `MelhorEnvioDriver.java`, `ShippingService.java` |

### Fase 4 — 🔵 Correções Baixas

| ID | Descrição | Arquivos |
|----|-----------|----------|
| B1 | Tipar `getUserAddresses()` sem raw types | `MelhorEnvioClient.java` |
| B2 | Timeout configurável via `application.yml` | `MelhorEnvioClient.java` |
| B3 | Expor `getCompanies()` no service/controller | `MelhorEnvioAdminService.java`, `AdminOrderController.java` |
| B4 | DTO para `search()` | `MelhorEnvioSearchResponse.java` (novo) |

### Fase 5 — 📡 Webhook Melhor Envio

| ID | Descrição | Arquivos |
|----|-----------|----------|
| W1 | Controller público `POST /api/webhooks/melhor-envio` com validação HMAC-SHA256 | `MelhorEnvioWebhookController.java` (novo) |
| W2 | Serviço de processamento de eventos (order.created, .generated, .posted, .delivered, .cancelled, .undelivered) | `MelhorEnvioWebhookService.java` (novo) |
| W3 | Atualizar Order conforme evento (trackingCode, labelUrlMe, status) | webhook service |

### Fase 6 — ✅ Testes

| Teste | Ação |
|-------|------|
| `ShippingAutomationServiceDDTTest.java` | Expandir — cenários `isAutomatic=false` (manual bypass), `isAutomatic=true` (respeita toggle) |
| `MelhorEnvioDriverDDTTest.java` | Expandir — custom_price/delivery_time, DCE key, services filter |
| `MelhorEnvioGatewayAdapterDDTTest.java` | Expandir — volume partitioning, tags.url null, DCE key |
| `MelhorEnvioWebhookControllerDDTTest.java` | **Novo** — todos os eventos, HMAC, idempotência |
| `MelhorEnvioWebhookServiceDDTTest.java` | **Novo** — processamento de cada evento |

## Especificação Técnica

### C1 — Separar fluxos automático/manual

```java
// ShippingAutomationService.java
public void automateShipping(Order order) {
    automateShipping(order, true); // default: automático
}

public void automateShipping(Order order, boolean isAutomatic) {
    // ... validações de status, provider, serviceId, items ...

    if (isAutomatic) {
        boolean autoGenerateLabel = isAutoGenerateLabelEnabled();
        if (!autoGenerateLabel) {
            log.info("Automação de frete desativada (autoGenerateLabel=false).");
            return;
        }
    }
    // ... resto do pipeline ...
}

// OrderService.java
public String generateShippingLabel(UUID orderId) {
    // ...
    shippingAutomationService.automateShipping(order, false); // manual
    // ...
}
```

### C2 — Fallback shippingServiceId

```java
// MelhorEnvioDriver.executeCalculate()
Object rawId = apiResponse.get("id");
String optionId;
if (rawId == null || rawId.toString().isBlank()) {
    // Fallback: hash determinístico do nome
    String name = apiResponse.get("name").toString();
    if (apiResponse.get("company") instanceof Map company) {
        name = company.get("name") + " - " + name;
    }
    optionId = "hash_" + Integer.toHexString(name.hashCode());
} else {
    optionId = rawId.toString();
}
option.put("id", optionId);
```

### C3 — custom_price / custom_delivery_time

```java
BigDecimal originalPrice = toBigDecimal(
    apiResponse.getOrDefault("custom_price", apiResponse.get("price")));
Integer deliveryTime = (Integer) apiResponse.getOrDefault(
    "custom_delivery_time", apiResponse.get("delivery_time"));
```

### C4 — options.dce.key

```java
// MelhorEnvioGatewayAdapter.prepareCartPayload()
String shippingModel = (String) seller.getOrDefault("shippingModel", "DCE");
if ("DCE".equalsIgnoreCase(shippingModel)) {
    String dceKey = (String) seller.get("dceKey");
    if (dceKey != null && !dceKey.isBlank()) {
        options.put("dce", Map.of("key", dceKey));
    }
}
```

### W1-W3 — Webhook

Endpoint: `POST /api/webhooks/melhor-envio` (público)
Validação: Cabeçalho `X-ME-Signature` → HMAC-SHA256 do body com secret do app
Idempotência: tabela `webhook_processed_events` com `provider=MELHOR_ENVIO`, `data_id`

Eventos processados:
- `order.generated` → atualiza `documentExpiryDate` no Order
- `order.posted` → preenche `trackingCode` com `data.tracking`
- `order.delivered` → muda status do Order para `DELIVERED`
- `order.cancelled` → limpa campos de etiqueta
- `order.undelivered` → registra no log (não altera status automaticamente)

Payload:
```json
{
    "event": "order.posted",
    "data": {
        "id": "0000aaaa-aa00-00aa-aa00-000000aaaaaa",
        "tracking": "XX000000000BR",
        "status": "posted",
        "tracking_url": "https://www.melhorrastreio.com.br/rastreio/XXXXXXXXX"
    }
}
```

## Critérios de Aceitação

1. `autoGenerateLabel=false` não bloqueia geração manual de etiqueta
2. `shippingServiceId` nunca é salvo como null no pedido
3. Preços usam `custom_price` com fallback para `price`
4. DCe key enviada no payload do carrinho
5. Sandbox alterna URL base corretamente
6. Erros de API são propagados para o usuário
7. Token não exposto em cmdline do processo
8. Volumes particionados por transportadora
9. Webhook recebe e processa eventos de etiqueta
10. Store exibe tracking atualizado em tempo real
11. `./scripts/backend.sh` passa sem erros
