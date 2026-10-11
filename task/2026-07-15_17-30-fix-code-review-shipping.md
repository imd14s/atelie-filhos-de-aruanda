# Fix pós-Code Review — Correção de Frete (Checkout)

**Data de Criação:** 2026-07-15 17:30
**Agente:** OpenCode Claude

---

## Issues a Resolver

| # | Tipo | Descrição | Arquivo |
|---|------|-----------|---------|
| 1 | Cosmético | `{}` órfão na mensagem de log — exceção preenche o placeholder indevidamente | `OrderService.java:228` |
| 2 | Cosmético | Indentação inconsistente na linha `option.put("id", ...)` — extra tabs | `MelhorEnvioDriver.java:365` |
| 3 | Cobertura | Testes backend existentes não cobrem o novo comportamento de recalcular `shippingServiceId/name` nem o throw no catch | Backend tests |
| 4 | Cobertura | Sem teste unitário para a validação `\\d+` em `MelhorEnvioGatewayAdapter.prepareCartPayload()` | `MelhorEnvioGatewayAdapter.java` |

---

## Issue #1 — `{}` órfão em `OrderService.java:228`

### Problema
```java
log.error("Erro ao re-calcular frete para pedido {}. Impedindo criação.", exception);
```
O `{}` não tem argumento correspondente. SLF4J usa o `exception` para preencher o placeholder (exibindo `toString()` no corpo da mensagem) e também imprime o stack trace. A mensagem final soa estranha: `"Erro ao re-calcular frete para pedido java.lang.RuntimeException: .... Impedindo criação."`.

### Abordagens

| # | Abordagem | Prós | Contras |
|---|-----------|------|---------|
| A | Remover `{}` da mensagem: `"Erro ao re-calcular frete para pedido. Impedindo criação."` | Simples, 1 caractere removido | Perde o placeholder se um dia quiseremos logar o orderId |
| B | Substituir por `{}` com argumento: `log.error("Erro ao re-calcular frete para pedido {}. Impedindo criação.", order.getId(), exception);` | Mais informativo, loga o ID do pedido | Requer acesso ao `order.getId()` — verificar se está disponível no escopo |

**Recomendada:** Opção A — menor impacto, corrige o problema sem introduzir dependência.

---

## Issue #2 — Indentação inconsistente em `MelhorEnvioDriver.java:365`

### Problema
```java
      option.put("delivery_time", apiResponse.get("delivery_time"));  // 6 espaços
						option.put("id", apiResponse.get("id"));                          // tabs+espaços extras
						option.put("free_shipping", isFree);                              // igual à linha acima
```
A linha 365 (`id`) e 366 (`free_shipping`) estão com indentação maior que a linha 364 (`delivery_time`).

### Abordagens

| # | Abordagem | Prós | Contras |
|---|-----------|------|---------|
| A | Ajustar indentação das 3 linhas (364-366) para o mesmo nível | Corrige a origem do problema | Pode gerar diff maior que o necessário |
| B | Ajustar apenas a linha 365 para o nível da 364 | Mínimo diff | Linha 366 continua com indentação errada (já existia antes) |

**Recomendada:** Opção A — alinhar as 3 linhas para o mesmo nível (6 espaços, que é o padrão do bloco).

---

## Issue #3 — Gap de cobertura: BUG#3/BUG#5 sem teste

### Problema
Os testes existentes (`OrderServiceTest`, `CheckoutDDTTest`) não verificam:
- Se `shippingServiceId`/`shippingServiceName` são atualizados pelo recálculo
- Se o `catch` lança exceção quando o recálculo falha

### Abordagens

| # | Abordagem | Prós | Contras |
|---|-----------|------|---------|
| A | Criar novo arquivo de teste DDT específico para o recálculo de frete | Isolado, sem tocar testes existentes | Requer novo arquivo, precisa seguir padrão DDT do projeto |
| B | Modificar `OrderServiceTest` existente para adicionar cenários | Aproveita setup já existente | Viola regra "nunca modificar testes" — requer autorização |
| C | Não criar testes agora — confiar nos testes de integração/E2E | Zero risco de quebrar regra de testes | Gap de cobertura no nível unitário |

**Recomendada:** Opção A — criar um novo arquivo `OrderServiceShippingRecalculationDDTTest.java` no mesmo pacote, seguindo o padrão DDT do projeto. Não modifica testes existentes.

---

## Issue #4 — Gap de cobertura: BUG#4 sem teste

### Problema
A validação `serviceId.matches("\\d+")` em `MelhorEnvioGatewayAdapter.prepareCartPayload()` não tem teste unitário direto.

### Abordagens

| # | Abordagem | Prós | Contras |
|---|-----------|------|---------|
| A | Criar novo teste DDT isolado para `MelhorEnvioGatewayAdapter` | Cobre valid/invalid/null/malformed | Requer mock do `authService` e `client` — setup mais pesado |
| B | Adicionar cenário no `ShippingAutomationServiceDDTTest` existente | Aproveita mock do `shippingGateway` já existente | O `shippingGateway` é mockado, não chama o adapter real — não testaria a validação |
| C | Testar via integração/E2E com serviceId inválido real | Exercita o caminho completo | Mais lento, depende de ambiente com backend rodando |

**Recomendada:** Opção A — criar novo teste unitário DDT. O adapter usa `authService` e `client` que são injetados via construtor, então o setup com Mockito é direto.

---

## Resumo das Ações Recomendadas

| Issue | Ação | Estado |
|-------|------|--------|
| #1 | Remover `{}` da mensagem de log | ✅ |
| #2 | Alinhar indentação das linhas 364-366 | ✅ |
| #3 | Criar `OrderServiceShippingRecalculationDDTTest.java` | ✅ (6 cenários DDT) |
| #4 | Criar `MelhorEnvioGatewayAdapterValidationTest.java` | ✅ (7 cenários DDT) |

**Status:** ✅ CONCLUÍDO — mergeado em `dev` via commit `3b162ec5`  
**Worktree:** `../fix-shipping-checkout-6bugs` (removido)  
**Branch:** `fix/shipping-checkout-6bugs` (deletada)
