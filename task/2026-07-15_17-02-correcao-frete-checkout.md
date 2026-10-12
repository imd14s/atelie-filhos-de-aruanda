# Correção do Frete (Checkout) — 6 Bugs

**Data de Criação:** 2026-07-15 17:02
**Agente:** OpenCode Claude

---

## Hierarquia de Verdade

BD → Testes Backend → Backend → Testes Frontend → Frontend

**Regras:**
- Nunca modificar testes
- Nunca modificar backend sem autorização explícita
- Atualizar `docs/spec/shipping.md` ao final para refletir as correções

---

## Árvore de Dependência

```
BUG#1 (frontend, isolado)
BUG#2 (backend, isolado) ──┐
BUG#5 (backend, isolado) ──┤
BUG#3 (backend, pós BUG#5) ─┼── BUG#4 (backend, depende BUG#2)
BUG#6 (frontend, isolado) ──┘
```

---

## BUG#1 — CartDrawer → CheckoutPage: estado `cep` perdido na navegação

### Problema
`CartDrawer.tsx:309` navega com `{ shippingSelected, cepCode }`.
`CheckoutPage.tsx:74` destrutura `{ shippingSelected, cep }`.
`cep` é sempre `undefined` quando o usuário vem do CartDrawer.

### Abordagem Recomendada: Alinhar chave no CartDrawer
Trocar `cepCode` → `cep` no objeto passado para `navigate()`.

### Especificação Técnica

**Arquivo:** `store/src/components/CartDrawer.tsx`

Linha 309:
```typescript
// ANTES
navigate('/checkout', { state: { shippingSelected, cepCode } });

// DEPOIS
navigate('/checkout', { state: { shippingSelected, cep } });
```

### Critérios de Aceitação
1. `cep` em `CheckoutPage.tsx:74` não é mais `undefined` quando vindo do `CartDrawer`
2. `initCheckout` na linha 288 executa `handleCalculateShipping(cep)` corretamente
3. Navegação existente de outros componentes (que já usam `cep`) continua funcionando

---

## BUG#2 — MelhorEnvioDriver perde campo `id` na filtragem de opções

### Problema
`MelhorEnvioDriver.java:337-367`: o `.map()` cria um novo `HashMap` e copia apenas `name`, `price`, `original_price`, `delivery_time`, `free_shipping`. O campo `id` da API é descartado.

`ShippingService.java:90-93` usa `shippingOption.get("id")` → `null` → fallback para `shippingOption.get("name")`.

### Abordagem Recomendada: Adicionar `id` ao map filtrado
Incluir `option.put("id", apiResponse.get("id"))` no mapa de cada opção filtrada.

### Especificação Técnica

**Arquivo:** `backend/.../infrastructure/service/shipping/MelhorEnvioDriver.java`

Inserir após linha 364 (`option.put("delivery_time", ...)`) e antes de `return option`:
```java
option.put("id", apiResponse.get("id"));
```

O `apiResponse.get("id")` retorna `Integer` (ID numérico da transportadora na API Melhor Envio, ex: `1`, `2`). Será convertido para `String` no `ShippingService.java:91` via `.toString()`.

**Fluxo corrigido:**
```
API Melhor Envio retorna { id: 1, name: "PAC", price: 25.90, ... }
  → MelhorEnvioDriver copia id para option map
    → ShippingService lê id → "1"
      → ShippingOptionVO(id="1", name="PAC", ...)
```

### Critérios de Aceitação
1. `ShippingOptionVO.id` contém o ID numérico da API (ex: `"1"`, `"2"`) em vez do nome
2. `ShippingService.java:91` encontra `shippingOption.get("id")` não-nulo
3. Fallback para `getName()` nunca é acionado para opções do Melhor Envio

---

## BUG#5 — `shippingServiceId`/`shippingServiceName` não recalculados no servidor

### Problema
`OrderService.java:138`: `shippingServiceId` e `shippingServiceName` são setados diretamente do request.
O recálculo (198-221) só corrige `shippingCost`. Se o matching por `id` falha, mantém `serviceId` inválido do frontend.

### Abordagem Recomendada: Atualizar serviceId/name no recálculo
Após encontrar a opção no matching, setar `shippingServiceId` e `shippingServiceName` da opção encontrada.

### Especificação Técnica

**Arquivo:** `backend/.../application/service/order/OrderService.java`

No bloco de recálculo (linhas 198-221), modificar o `filter().map().findFirst().orElse()` para também capturar a opção encontrada e atualizar os campos:

```java
// 1. RE-CÁLCULO DE FRETE (Zero Trust)
BigDecimal recalculatedShippingCost = BigDecimal.ZERO;
if (request.shippingZipCode() != null && !request.shippingZipCode().isBlank()) {
    try {
        var shippingItems = request.items().stream().map(orderItem -> (Object) orderItem)
                .collect(java.util.stream.Collectors.toList());

        var quoteResponse = shippingService.quote(request.shippingZipCode(), totalOrder,
                request.shippingProvider(), shippingItems);

        if (quoteResponse != null && quoteResponse.options() != null && !quoteResponse.options().isEmpty()) {
            var matchedOption = quoteResponse.options().stream()
                .filter(opt -> opt.id() != null && opt.id().equals(request.shippingServiceId()))
                .findFirst();

            if (matchedOption.isPresent()) {
                var option = matchedOption.get();
                recalculatedShippingCost = option.price();
                order.setShippingServiceId(option.id());
                order.setShippingServiceName(option.name());
            } else {
                // Fallback: usar primeira opção (mais barata por padrão)
                var firstOption = quoteResponse.options().get(0);
                recalculatedShippingCost = quoteResponse.shippingCost() != null
                    ? quoteResponse.shippingCost()
                    : firstOption.price();
                order.setShippingServiceId(firstOption.id());
                order.setShippingServiceName(firstOption.name());
            }
        }
    } catch (Exception exception) {
        log.error("Erro ao re-calcular frete para pedido {}. Impedindo criação.", exception);
        throw new RuntimeException("Falha no recálculo de frete — servidor não pode verificar valor.", exception);
    }
}
order.setShippingCost(recalculatedShippingCost);
```

**Pontos-chave:**
1. Se encontrar matching → usa a opção correspondente (id, name, price)
2. Se não encontrar matching → fallback para primeira opção
3. Se exception → **lança exceção** (não aceita valor do frontend)
4. Linha 138 original que seta `shippingServiceId`/`shippingServiceName` do request permanece como fallback inicial (antes do recálculo)

### Critérios de Aceitação
1. `shippingServiceId` no pedido final corresponde a uma opção válida do recálculo
2. `shippingServiceName` no pedido final corresponde ao nome real da transportadora na cotação
3. Quando o frontend envia `serviceId` divergente, o servidor corrige para o valor real
4. Exceção no recálculo impede a criação do pedido (não aceita valor arbitrário)

---

## BUG#3 — OrderService fallback silencioso aceita frete do frontend sem validação

### Problema
`OrderService.java:215-218`: no `catch`, atribui `recalculatedShippingCost = request.shippingCost()` — valor do frontend — sem validação.

### Abordagem Recomendada: Lançar exceção em vez de aceitar valor do frontend
Manter Zero Trust: se o servidor não consegue recalcular, impede o pedido.

### Especificação Técnica
**Nota:** A implementação deste bug está **incorporada na especificação do BUG#5 acima** — o bloco `catch` no BUG#5 já lança exceção em vez de aceitar `request.shippingCost()`.

### Critérios de Aceitação
1. Se o recálculo de frete lançar exceção, o pedido **não é criado**
2. Erro é logado com nível `ERROR`
3. Usuário recebe erro 500 com mensagem genérica (não expõe detalhes internos)

---

## BUG#4 — MelhorEnvioGatewayAdapter faz `Integer.parseInt` em `serviceId` não numérico

### Problema
`MelhorEnvioGatewayAdapter.java:85`: `Integer.parseInt(order.getShippingServiceId())` — sem validação. Com BUG#2 ativo (ou outro cenário), `serviceId` pode ser não numérico.

### Abordagem Recomendada: Validar + tratar erro com mensagem clara
Verificar se `shippingServiceId` é numérico antes do `parseInt`. Se não for, logar erro e lançar exceção descritiva.

### Especificação Técnica

**Arquivo:** `backend/.../infrastructure/shipping/melhorenvio/adapter/MelhorEnvioGatewayAdapter.java`

```java
private Map<String, Object> prepareCartPayload(Order order, Map<String, Object> seller) {
    Map<String, Object> payload = new HashMap<>();

    // Validar que shippingServiceId é numérico (ID da transportadora no Melhor Envio)
    String serviceId = order.getShippingServiceId();
    if (serviceId == null || !serviceId.matches("\\d+")) {
        throw new IllegalStateException(
            "shippingServiceId inválido para geração de etiqueta: '" + serviceId + "'. " +
            "O ID deve ser numérico (ex: 1, 2). Verifique se o pedido tem um serviceId válido."
        );
    }
    payload.put("service", Integer.parseInt(serviceId));
    // ... resto do método
}
```

**Observação:** Com BUG#2 + BUG#5 corrigidos, `shippingServiceId` sempre será numérico. Esta validação é uma camada de defesa adicional.

### Critérios de Aceitação
1. `serviceId` não numérico → `IllegalStateException` com mensagem clara
2. `serviceId` numérico → `Integer.parseInt` executa normalmente
3. Erro é logado com nível `ERROR` antes de lançar exceção

---

## BUG#6 — `handleCalculateShipping` usa campo instável `provider` (name) para persistir seleção

### Problema
`CheckoutPage.tsx:190`: `order.provider === prevShipping.provider` — usa `provider` que é mapeado de `shippingOption.name`. Nomes podem variar entre cotações.

### Abordagem Recomendada: Usar `id` em vez de `provider`
Trocar o matching para `order.id === prevShipping.id` — campo único e estável.

### Especificação Técnica

**Arquivo:** `store/src/pages/CheckoutPage.tsx`

```typescript
// ANTES (linha 190)
const stillAvailable = displayOptions.find(order => order.provider === prevShipping.provider);

// DEPOIS
const stillAvailable = displayOptions.find(order => order.id === prevShipping.id);
```

**Pré-requisito:** `ShippingOption.id` deve estar populado — garantido pela correção do BUG#2 e pelo fato de que o frontend já recebe o campo `id` da API (via `ShippingOptionResponse`).

### Critérios de Aceitação
1. Matching entre cotações usa `id` em vez de `provider`
2. Seleção de frete é preservada mesmo quando o nome da transportadora varia (ex: "PAC" → "Correios PAC")
3. Continuidade: `id` não muda entre chamadas de API para a mesma transportadora

---

## Atualização da Spec (`docs/spec/shipping.md`)

Após todas as correções, adicionar as seguintes entradas em `Security Considerations` ou `Known Issues`:

| Issue | Status | Descrição |
|-------|--------|-----------|
| CEP perdido CartDrawer → Checkout | Fixed | Chave alinhada: `cepCode` → `cep` no navigate |
| ID de frete perdido no MelhorEnvioDriver | Fixed | `id` adicionado ao map de opções filtradas |
| Fallback de frete sem validação | Fixed | Exceção no recálculo impede pedido |
| parseInt em serviceId não numérico | Fixed | Validação `\\d+` antes do parse |
| serviceId/name não recalculados | Fixed | Recálculo atualiza id, name e cost |
| Matching de seleção por nome | Fixed | `id` substitui `provider` no matching |

---

---

**Status:** ✅ CONCLUÍDO  
**Merge commit:** `3b162ec5` (merge para `dev`)  
**Data de conclusão:** 2026-07-15 20:30

---

## Fluxo de Dados Corrigido

```
CartDrawer envia cep (BUG#1 corrigido)
  → CheckoutPage recebe cep = "01310100"
    → initCheckout chama handleCalculateShipping(cep)
      → API /shipping/quotes
        → MelhorEnvioDriver preserva id (BUG#2 corrigido)
          → Frontend recebe ShippingOption.id = "1"
            → Frontend envia serviceId = "1"
              → OrderService.createOrder recalcula e corrige serviceId/serviceName (BUG#5 corrigido)
                → Exception no recálculo CANCELA pedido (BUG#3 corrigido)
                  → MelhorEnvioGatewayAdapter parseInt("1") = 1 → OK (BUG#4 corrigido)
                    → BUG#6: matching por id mantém seleção entre recálculos
```
