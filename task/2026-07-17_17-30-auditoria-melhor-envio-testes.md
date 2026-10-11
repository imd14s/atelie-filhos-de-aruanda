# Auditoria e Correção da Integração Melhor Envio + Expansão de Testes

**Data de Criação:** 2026-07-17 17:30
**Agente:** OpenCode

## Objetivo
Corrigir os gaps identificados na auditoria da integração Melhor Envio vs documentação oficial e expandir a cobertura de testes unitários.

## Arquivos a Modificar

### Fase 1 — Correções (G1-G5)

| Arquivo | Mudança |
|---------|---------|
| `MelhorEnvioClient.java` | Adicionar `addReverseToCart()` → `POST /api/v2/me/cart/reverse`; adicionar `getCompanies()` → `GET /api/v2/me/shipment/companies` |
| `MelhorEnvioDriver.java` | Refatorar `executeCreateReverseLabel` para usar payload correto da doc (com `new_sender_mail`, `new_sender_phone`, `package` em vez de `volumes`) |
| `MelhorEnvioGatewayAdapter.java` | `to.state_register` dinâmico do order |
| `Order.java` (domain) | Adicionar campo `stateRegister` |
| `MelhorEnvioAdminService.java` | Unificar `getBalance` + `getBalanceCurrency` em cache local com TTL |

### Fase 2 — Novos Testes

| Arquivo | Mudança |
|---------|---------|
| `MelhorEnvioAdminServiceTest.java` | **Novo** — ~12 cenários DDT (balance, labelInfo, print, preview, cancel, cancellable, tracking, sellerInfo) |
| `MelhorEnvioGatewayAdapterDDTTest.java` | Expandir — +generateLabelUrl, +checkout, +addToCart seller validation |
| `MelhorEnvioDriverDDTTest.java` | Expandir — volume consolidation edge cases, reverse payload |
| `MelhorEnvioAuthServiceDDTTest.java` | Expandir — config ausente, JSON inválido, apiKey vazia |

### Fase 3 — Remover Hardcode

| Arquivo | Mudança |
|---------|---------|
| `MelhorEnvioGatewayAdapterDDTTest.java` | ArgumentCaptor para validar payload real |
| `MelhorEnvioDriverDDTTest.java` | ArgumentCaptor para validar payload real |

## Especificação Técnica

### Fase 1.1 — `MelhorEnvioClient.addReverseToCart()`
```java
public Map<String, Object> addReverseToCart(String baseUrl, String token, Map<String, Object> payload) {
    return parseMap(curlPost(baseUrl + "/api/v2/me/cart/reverse", token, payload), "addReverseToCart");
}
```

### Fase 1.2 — `MelhorEnvioClient.getCompanies()`
```java
public List<Map<String, Object>> getCompanies(String baseUrl, String token) {
    // ...
}
```

### Fase 1.3 — Refatorar `MelhorEnvioDriver.executeCreateReverseLabel()`
- NÃO usar `addToCart` — usar `addReverseToCart`
- Payload deve conter: `service`, `new_sender_mail`, `new_sender_phone`, `insurance_value`
- `from` = customer (remetente), `to` = seller (destinatário)
- `package` em vez de `volumes` (usar `Map.of("weight", ..., "height", ..., "width", ..., "length", ...)`)
- `options` com `reverse: true`

### Fase 1.4 — `stateRegister` no Order
- Adicionar `stateRegister` field (String, nullable) no `Order.java`
- `MelhorEnvioGatewayAdapter` linha 184: usar `order.getStateRegister()` em vez de `"ISENTO"`

### Fase 1.5 — Cache de balance
- `MelhorEnvioAdminService`: adicionar cache interno (`Map<String, Object> cachedBalance + Instant cacheExpiry`)
- TTL 30 segundos

## Critérios de Aceitação

- [ ] Todos os testes existentes continuam passando
- [ ] `./scripts/backend.sh` compila e testa sem erros
- [ ] Novos testes adicionados com cobertura DDT
- [ ] G1-G5 corrigidos conforme especificação
- [ ] Hardcode removido com ArgumentCaptor
