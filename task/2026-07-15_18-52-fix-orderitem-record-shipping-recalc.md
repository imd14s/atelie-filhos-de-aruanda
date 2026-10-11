# Fix: Conversão de OrderItem Record para ShippingItem no Recálculo de Frete

**Data de Criação:** 2026-07-15 18:52
**Agente:** OpenCode Claude

---

## Contexto

O `OrderService.createOrder()` recalcula o frete como medida Zero Trust (linhas 198-221). Para isso, passa os itens do pedido ao `ShippingService.quote()`, que repassa aos drivers de frete (MelhorEnvioDriver, J3FlexDriver).

Esses drivers usam **reflection** com `getMethod("getProductId")` para extrair dados dos itens — formato Java Beans (`getProductId()`, `getQuantity()`).

## Problema

```java
// OrderService.java:202-203 — passa o record diretamente
var shippingItems = request.items().stream()
    .map(orderItem -> (Object) orderItem)  // OrderItem é um record!
    .collect(Collectors.toList());
```

`CreateOrderRequest.OrderItem` é um **Java record** cujos accessors são `productId()` e `quantity()` — **sem** prefixo `get`.

A reflection `getMethod("getProductId")` lança `NoSuchMethodException`, que é silenciosamente capturada → `productId = null` → item ignorado → 0 produtos enviados à API → frete R$ 0,00.

## Causa Raiz

**Commit:** `710531db` (07/abr/2026) — substituiu a conversão correta para `ShippingItem` por `.map(i -> (Object) i)`.

## Solução Proposta

Converter `OrderItem` records para `ShippingQuoteRequest.ShippingItem` objects antes de passar ao `ShippingService.quote()`. `ShippingItem` é uma classe Java regular com `getProductId()`/`getQuantity()` — já suportada pelos drivers.

## Arquivos a Modificar

| Arquivo | Ação |
|---------|------|
| `backend/src/test/java/.../service/order/OrderServiceTest.java` | **Primeiro:** adicionar teste com `ArgumentCaptor` que captura os itens e verifica que são do tipo `ShippingItem` |
| `backend/src/main/java/.../application/service/order/OrderService.java` | **Depois:** converter `OrderItem` → `ShippingItem` no recálculo |

## Especificação Técnica

### Teste (OrderServiceTest.java)

Adicionar método `createOrder_shouldConvertOrderItemToShippingItem()` que:
1. Cria `CreateOrderRequest` com produtos e CEP válido
2. Usa `ArgumentCaptor<List>` para capturar o argumento `items` da chamada a `shippingService.quote()`
3. Verifica que os itens são instância de `ShippingQuoteRequest.ShippingItem` (não de `CreateOrderRequest.OrderItem`)
4. Verifica que `productId` e `quantity` foram preservados na conversão

### Correção (OrderService.java)

No bloco de recálculo (linhas 202-203), **ANTES**:
```java
var shippingItems = request.items().stream()
    .map(orderItem -> (Object) orderItem)
    .collect(java.util.stream.Collectors.toList());
```

**DEPOIS:**
```java
var shippingItems = request.items().stream()
    .map(orderItem -> {
        var shippingItem = new com.atelie.ecommerce.application.dto.shipping.ShippingQuoteRequest.ShippingItem();
        shippingItem.setProductId(orderItem.productId());
        shippingItem.setQuantity(orderItem.quantity());
        return (Object) shippingItem;
    })
    .collect(java.util.stream.Collectors.toList());
```

## Validação

1. Teste novo falha ANTES da correção (TDD — captura o bug)
2. Teste novo passa APÓS a correção
3. Testes existentes continuam passando
4. `./scripts/backend.sh` compila e testa sem erros

## Workflow

1. ✅ Criar worktree/branch: `fix/shipping-item-record-conversion`
2. ✅ Escrever teste → execução → falha (captura o bug)
3. ✅ Apresentar resultado para aprovação do usuário
4. ✅ Implementar correção
5. ✅ Validar (testes + pre-push)
6. ✅ Commit e merge com `dev`

---

**Status:** ✅ CONCLUÍDO  
**Merge commit:** `3077e04c` (fast-forward para `dev`)  
**Data de conclusão:** 2026-07-15 20:10
