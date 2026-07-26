# Integração Completa Melhor Envio — Etiquetas, Rastreio e Dashboard

**Data de Criação:** 2026-07-15 14:30
**Agente:** OpenCode (Claude)

---

## Objetivo

Corrigir e completar a integração com a API do Melhor Envio para:
1. Pipeline correto de geração de etiquetas (checkout → generate → print)
2. Captura automática do código de rastreio após compra da etiqueta
3. Endpoints administrativos para gerenciamento manual de etiquetas
4. Dashboard com UI completa para gerenciar envios
5. Store exibindo tracking code com links por transportadora

---

## Contexto — Problemas Detectados

### 1. Fluxo de Geração de Etiqueta Incorreto
A API do Melhor Envio exige 3 passos: `checkout → generate → print`. O código atual pula `generate` (`POST /api/v2/me/shipment/generate`) e chama `print` direto.

### 2. Tracking Code Nunca é Capturado
`ShippingAutomationService.automateShipping()` executa `addToCart → checkout → generateLabelUrl`, mas nunca busca o tracking. O endpoint `GET /api/v2/me/orders/{id}` contém o tracking, mas é descartado.

### 3. Interface ShippingGateway Muito Limitada
A interface atual tem apenas 3 métodos. Faltam: `generateLabel()`, `fetchTrackingCode()`.

### 4. Dashboard sem Controle Manual
OrderDetailModal exibe tracking/label como apenas leitura. Não há botões para gerar, visualizar ou cancelar etiqueta.

### 5. Store tracking sempre vazio
OrderDetailPage já renderiza trackingCode, mas ele nunca é preenchido.

---

## Arquivos a Modificar/Criar

### Fase 1 — Backend Core (Pipeline de Etiqueta + Tracking)

| Arquivo | Ação |
|---------|------|
| `backend/src/main/java/.../domain/shipping/gateway/ShippingGateway.java` | **Modificar** — adicionar `generateLabel()`, `fetchTrackingCode()` |
| `backend/src/main/java/.../infrastructure/shipping/melhorenvio/MelhorEnvioClient.java` | **Modificar** — adicionar `generate()`, `getOrderInfo()`, `getTracking()` |
| `backend/src/main/java/.../infrastructure/shipping/melhorenvio/adapter/MelhorEnvioGatewayAdapter.java` | **Modificar** — implementar novos métodos da interface |
| `backend/src/main/java/.../application/service/order/ShippingAutomationService.java` | **Modificar** — novo pipeline (addToCart → checkout → generate → print → fetchTracking → save) |
| `backend/src/test/.../ShippingAutomationServiceDDTTest.java` | **Modificar** — adicionar mock de `generateLabel()` e `fetchTrackingCode()` |
| `backend/src/test/.../MelhorEnvioGatewayAdapterDDTTest.java` | **Criar** — testes unitários do adapter |

### Fase 2 — Backend Admin (Endpoints + Saldo)

| Arquivo | Ação |
|---------|------|
| `backend/src/main/java/.../application/service/shipping/MelhorEnvioAdminService.java` | **Criar** — orquestração admin (balance, labelInfo, cancel, tracking, search, printFile, preview, cancellable, dace) |
| `backend/src/main/java/.../application/dto/shipping/MelhorEnvioBalanceResponse.java` | **Criar** — DTO |
| `backend/src/main/java/.../application/dto/shipping/MelhorEnvioLabelResponse.java` | **Criar** — DTO |
| `backend/src/main/java/.../application/dto/shipping/MelhorEnvioCancelRequest.java` | **Criar** — DTO |
| `backend/src/main/java/.../application/dto/shipping/AdminOrderShippingRequest.java` | **Criar** — DTO |
| `backend/src/main/java/.../infrastructure/shipping/melhorenvio/MelhorEnvioClient.java` | **Modificar** — adicionar `getBalance()`, `printFile()`, `preview()`, `cancel()`, `cancellable()`, `search()` |
| `backend/src/main/java/.../api/admin/AdminOrderController.java` | **Modificar** — adicionar 8 endpoints admin (shipping PATCH, balance, generate, print, preview, cancel, tracking, dace) |
| `backend/src/main/java/.../application/service/order/OrderService.java` | **Modificar** — adicionar `updateOrderShipping()` |
| Testes DDT (3 novos arquivos) | **Criar** — MelhorEnvioAdminServiceDDTTest, AdminOrderControllerShippingDDTTest, OrderServiceShippingDDTTest |

### Fase 3 — Dashboard UI (Gerenciar Envio)

| Arquivo | Ação |
|---------|------|
| `dashboard/src/services/OrderService.ts` | **Modificar** — adicionar 9 métodos (updateShipping, getBalance, generateLabel, printLabel, previewLabel, cancelLabel, getTrackingStatus, printDace) |
| `dashboard/src/pages/orders/OrderDetailModal.tsx` | **Modificar** — adicionar seção "Gerenciar Envio" com saldo, etiqueta, tracking manual, cancelamento + TrackingPrompt ao marcar como enviado |
| `dashboard/src/components/shipping/MelhorEnvioConfig.tsx` | **Modificar** — exibir saldo da carteira |
| Testes | **Criar** — OrderDetailModalDDT.test.tsx |

### Fase 4 — Store (Exibição de Tracking)

| Arquivo | Ação |
|---------|------|
| `store/src/pages/OrderDetailPage.tsx` | **Modificar** — adicionar links de rastreio por transportadora (Correios, Jadlog) |
| Testes | **Modificar** — OrderDetailPage.test.tsx verificar renderização de tracking |

---

## Especificação Técnica

### Fase 1.1 — ShippingGateway.java (Interface)

Adicionar à interface de domínio:

```java
/**
 * Gera a etiqueta após o checkout. Passo obrigatório antes da impressão.
 * @param shippingExternalId O ID externo do frete (retornado pelo addToCart)
 * @return true se a geração foi bem-sucedida
 */
boolean generateLabel(String shippingExternalId);

/**
 * Captura o código de rastreio da transportadora para uma etiqueta.
 * @param shippingExternalId O ID externo do frete
 * @return O código de rastreio, se disponível
 */
Optional<String> fetchTrackingCode(String shippingExternalId);
```

### Fase 1.2 — MelhorEnvioClient.java (Novos endpoints via curl)

Adicionar métodos seguindo o padrão `curlPost` existente:

| Método | Endpoint |
|--------|----------|
| `generate()` | `POST /api/v2/me/shipment/generate` |
| `getOrderInfo()` | `GET /api/v2/me/orders/{id}` |
| `getTracking()` | `POST /api/v2/me/shipment/tracking` |

### Fase 1.3 — MelhorEnvioGatewayAdapter.java (Implementação)

Implementar `generateLabel()` chamando `client.generate()` e `fetchTrackingCode()`:
1. Chama `client.getOrderInfo()` → extrai campo "tracking"
2. Fallback: se não encontrar, chama `client.getTracking()`

### Fase 1.4 — ShippingAutomationService.java (Novo Pipeline)

Substituir pipeline atual por:

```
1. addToCart()               → salva shippingIdExternal
2. checkout()                → COMPRA a etiqueta
3. generateLabel()   [NOVO] → GERA a etiqueta (POST /generate)
4. generateLabelUrl()        → URL de impressão (POST /print)
5. fetchTrackingCode() [NOVO] → captura tracking (GET /orders/{id})
6. order.setTrackingCode()   → salva no banco
7. orderRepository.save()    → persiste
```

### Fase 1.5 — Testes

**ShippingAutomationServiceDDTTest:** Adicionar cenários T12 e T13.
**MelhorEnvioGatewayAdapterDDTTest (NOVO):** T01-T05 testando generateLabel e fetchTrackingCode.

### Fase 2 — Endpoints Admin

**MelhorEnvioAdminService** (NOVO): Serviço com métodos:
- `getBalance()` → GET /api/v2/me/balance
- `getLabelInfo(orderId)` → GET /api/v2/me/orders/{orderId}
- `generateLabel(orderId)` → gera etiqueta
- `printLabel(orderId, format)` → GET /api/v2/me/imprimir/{format}/{orderId}
- `previewLabel(orderId)` → POST /api/v2/me/shipment/preview
- `cancelLabel(orderId, reason)` → POST /api/v2/me/shipment/cancel
- `checkCancellable(orderId)` → POST /api/v2/me/shipment/cancellable
- `printDace(orderId, format)` → GET /api/v2/me/imprimir/dace/{format}/{order_id}
- `getTracking(orderId)` → POST /api/v2/me/shipment/tracking
- `searchOrder(query)` → GET /api/v2/me/orders/search?q={query}

**DTOs:** 4 novos records.
**AdminOrderController:** 8 novos endpoints REST (`@PreAuthorize("hasRole('ADMIN')")`).
**OrderService:** novo método `updateOrderShipping()`.

### Fase 3 — Dashboard

**OrderService.ts:** Adicionar 9 métodos axios.
**OrderDetailModal.tsx:** Nova seção "Gerenciar Envio" com:
- Saldo da carteira
- Ações: Gerar, Pré-visualizar, Imprimir (dropdown PDF/ZPL/JPEG)
- Tracking manual input + label custom URL
- Cancelamento com verificação e motivo
- TrackingPrompt ao marcar como enviado (se não tem tracking nem label)

**MelhorEnvioConfig.tsx:** Card de saldo da carteira.

### Fase 4 — Store

**OrderDetailPage.tsx:** Adicionar links por transportadora:
- Correios: `https://link.mercadolivre.com.br/tracking/{code}`
- Jadlog: `https://www.jadlog.com.br/tracking?trackingCode={code}`

---

## Árvore de Dependência

```
Fase 1 — Pipeline de etiqueta + tracking (backend)
  │
  ├──→ Fase 2 — Endpoints admin + saldo (backend)
  │      │
  │      └──→ Fase 3 — Dashboard UI (gerenciar envio)
  │
  └──→ Fase 4 — Store (tracking já funciona, ajustes cosméticos)
```

Ordem de execução: **Fase 1 → Fase 2 → Fase 3 → Fase 4**

---

## Critérios de Aceitação

1. **Pipeline de etiqueta:** Após pagamento, o sistema executa checkout → generate → print → fetchTracking, nesta ordem
2. **Tracking capturado:** Todo pedido com etiqueta Melhor Envio tem `trackingCode` preenchido
3. **Endpoints admin:** 8 novos endpoints REST funcionando, retornando dados corretos
4. **Dashboard funcional:** Botões de gerar, visualizar, imprimir e cancelar etiqueta operacionais
5. **Tracking manual:** Input de código de rastreio salva e persiste no banco
6. **TrackingPrompt:** Ao marcar como enviado sem tracking, modal pergunta se deseja informar
7. **Store:** Links de rastreio por transportadora funcionais
8. **Saldo:** Exibido no Dashboard na página de configuração e no modal do pedido
9. **Testes:** Todos os testes existentes continuam passando; novos testes cobrem cenários de sucesso e falha
10. **Validação:** `./scripts/backend.sh` passa sem erros

---

## Observações

- **Toda comunicação com API Melhor Envio** deve usar `curl` via subprocesso (WAF bloqueia HTTP clients Java)
- **Nenhuma migration necessária** — colunas `tracking_code`, `label_url_me`, `shipping_id_external` já existem
- Respeitar Clean Architecture: domain → application → infrastructure → api
- Seguir padrão DDT (Data-Driven Testing) com `@ParameterizedTest` + `@MethodSource`
