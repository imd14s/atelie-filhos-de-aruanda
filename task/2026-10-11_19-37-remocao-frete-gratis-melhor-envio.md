# Remoção do Frete Grátis do Melhor Envio + Banner some sem frete grátis

**Data de Criação:** 2026-10-11 19:37
**Agente:** OpenCode

---

## Contexto

O sistema tem DOIS mecanismos de frete grátis independentes:

1. **J3Flex (Entrega Local)** — por valor mínimo (`free_shipping_min` na config). Funciona, é testado e é o único em uso real.
2. **Melhor Envio** — por regras SpEL (`rules` no `config_json`), avaliadas por UF e valor. **Está morto em produção** (ver Problema).

Decisão de negócio: frete grátis fica **exclusivo do J3Flex**. O sistema de frete grátis do Melhor Envio será **removido**, deixando `TODO` para implementação em outra task.

## Problema (bug silencioso — causa raiz)

O frete grátis do Melhor Envio nunca é aplicado, por incompatibilidade de formato entre dashboard e backend:

1. O dashboard (`MelhorEnvioConfig.generateSpel`) gera a regra como **texto puro**, ex.: `region == 'SP' and total >= 200`, e grava em `config.rules`.
2. O backend (`MelhorEnvioDriver.executeCalculate`) repassa esse texto ao `RuleMatcher.matches()`, que espera **JSON** (`mapper.readTree(...)`) e só avalia SpEL se houver o campo `"expression"`. Texto puro não é JSON válido → `readTree` lança → catch → `RuleMatch(false, "invalid_match_json")` → **regra nunca casa**.
3. Mesmo se o dashboard enviasse JSON `{"expression": "..."}`, a expressão usa `region`/`total`, que **não existem** no contexto: o `RuleMatcher` só registra `#ctx` (RouteContext com `country`, `cep`, `cartTotal`, `attributes`). `region` (UF) sequer é derivada do CEP em lugar nenhum.

**Armadilha documentada:** uma regra criada sem UF e sem valor gera a expressão `true` — se o formato fosse corrigido ingenuamente, liberaria frete grátis para **todos** os pedidos. Por isso a remoção é a escolha segura enquanto só o J3Flex é usado.

**Por que os testes não pegaram:** `MelhorEnvioDriverDDTTest` usa **mock** do `RuleMatcher` (injeta "casou/não casou") em vez de exercitar a avaliação real — mesmo padrão de "verde falso" registrado na `MEMORIA.md` no bug de pagamento (testes que mockam a camada que calcula).

## Escopo

- Remover o frete grátis do Melhor Envio (backend + seção do dashboard).
- Remover os testes de frete grátis do ME (especificamente os que mockam o `RuleMatcher`).
- Fazer o banner da loja sumir quando não há frete grátis.
- Registrar na `MEMORIA.md` e atualizar `docs/spec/shipping.md`.

---

## Arquivos a Modificar

| Arquivo | Ação |
|---------|------|
| `backend/.../infrastructure/service/shipping/MelhorEnvioDriver.java` | Remover lógica de frete grátis (`rules`, `isFree`, `subtotal`, `ruleMatcher`) |
| `backend/src/test/.../shipping/MelhorEnvioDriverDDTTest.java` | Remover mock do `RuleMatcher`, `config rules`, cenário T03 e campo `mockFreeShippingRule` |
| `dashboard/src/components/shipping/MelhorEnvioConfig.tsx` | Remover seção "Regras de Frete Grátis" e helpers associados |
| `store/src/components/FreeShippingBanner.tsx` | Retornar `null` quando sem threshold |
| `store/src/components/FreeShippingBanner.test.tsx` | **Novo:** teste do banner (some sem threshold / mostra com threshold) |
| `docs/MEMORIA.md` | Novo registro no topo (problema, decisão, arquivos, validação) |
| `docs/spec/shipping.md` | Atualizar seção "Frete Grátis" e diagrama (J3Flex-only; ME removido) |

---

## Especificação Técnica

### 1. MelhorEnvioDriver.java (executeCalculate)

Remover:
- A leitura `Map<String, Object> rules = (Map<String, Object>) config.get("rules");`
- O bloco `boolean isFree = ...` (avaliação via `ruleMatcher.matches(routeCtx, spel)`)
- A linha `BigDecimal subtotal = DriverConfigReader.requireMoney(request.get("subtotal"), "subtotal");` (só existia para a regra; removê-la evita variável não usada — PMD/checkstyle)
- O campo `ruleMatcher`, o parâmetro correspondente no construtor e os imports de `RouteContext`/`RuleMatcher` (ficam sem uso neste driver)

Ajustar o mapeamento de cada opção para sempre:
```java
option.put("price", originalPrice);
option.put("free_shipping", false);
```

Deixar `TODO` no ponto exato da remoção:
```java
// TODO: Frete grátis do Melhor Envio (regras por UF/valor via config.rules) será implementado em outra task.
// Motivo da remoção: o dashboard gravava a regra como SpEL puro ("region == 'SP' and total >= 200"),
// mas o RuleMatcher exige JSON {"expression": "..."}, e as variáveis region/total não existem no
// contexto (#ctx = country/cep/cartTotal/attributes). Regra nunca casava. Enquanto isso, frete grátis
// é exclusivo do J3Flex (free_shipping_min).
```

**NÃO tocar** em `RuleMatcher`/`RouteContext` — usados pelo `DefaultServiceEngine` (roteamento de providers), independente do frete grátis.

### 2. MelhorEnvioDriverDDTTest.java

- Remover `@Mock private RuleMatcher ruleMatcher;` e o stub `lenient().when(ruleMatcher.matches(...))` do `setUp`.
- Remover `config.put("rules", Map.of("defaultRule", "false"));` do `setUp`.
- Remover o cenário **T03** ("Frete grátis via regra SpEL (preço zera nas opções)").
- Remover o campo `boolean mockFreeShippingRule` do record `CalculateScenario` e o bloco `if (scenario.mockFreeShippingRule) { ... }`.
- **Atenção:** remover o campo altera a aridade do construtor do record — TODAS as construções de cenário (T01–T09, T27–T29) precisam ter o booleano posicional correspondente removido.

**NÃO remover** (ligados ao J3Flex/roteamento, que permanecem):
- `J3FlexDriverFreeShippingDDTTest.java`
- `ShippingServiceDDTTest` → nested `FreeShippingThreshold` + `propagatesFreeShippingThresholdFromDriver`
- `ShippingControllerDDTTest.quote_WithFreeShipping_ReturnsFreeShipping` (mapeamento DTO)
- `DomainModelsDDTTest.RuleMatcherTests` + `RuleMatcherScenarioArguments` (roteamento)

### 3. MelhorEnvioConfig.tsx

- Remover toda a seção `{/* Regras de Frete Grátis */}` (a `<section>` com lista de regras e botões Nova Regra/remover).
- Remover: estado `rules`, funções `parseRules`, `generateSpel`, `addRule`, `removeRule`, `updateRule`, a interface `Rule` e a constante `UF_LIST`.
- Remover `rules` do payload de `onChange` e o campo `rules?: Record<string, unknown>` da interface `MelhorEnvioConfigData`.
- Manter: CEP de origem (`zipCode`), auto-geração de etiquetas (`autoGenerateLabel`) e saldo Melhor Envio.
- Deixar comentário: frete grátis do ME será implementado em outra task.

Efeito colateral benéfico: `handleSaveConfig` usa `JSON.stringify(configData)` (substituição total), então a chave `rules` órfã no `config_json` do banco é limpa no próximo save.

### 4. FreeShippingBanner.tsx (loja)

Hoje sempre renderiza. Passar a retornar `null` quando não há threshold:
```tsx
if (threshold == null || threshold <= 0) {
  return null;
}
```
Manter a mensagem com valor formatado quando há threshold.

### 5. FreeShippingBanner.test.tsx (novo, loja)

- Sem threshold (`null`) → não renderiza nada.
- Com threshold (> 0) → renderiza o texto contendo o valor formatado.
- (TDD: escrever o teste primeiro — o de "sem threshold" falha antes da mudança, pois hoje o banner sempre renderiza.)

`FreeShippingProgress` e `ShippingPolicyPage` já retornam `null`/tratam threshold nulo — sem mudança.

### 6. MEMORIA.md

Novo registro no topo ("Fix — Remoção do frete grátis do Melhor Envio (bug silencioso de formato de regra)"): problema (SpEL puro vs JSON esperado; variáveis inexistentes), por que os testes não pegaram (mock do RuleMatcher), decisão (J3Flex-only + remoção com TODO), banner, arquivos e validação.

### 7. docs/spec/shipping.md

A seção "### 4. Frete Grátis" e o diagrama "Fluxo 2: Frete Grátis" ainda descrevem regras SpEL por valor/CEP como ativas. Ajustar para: frete grátis via `free_shipping_min` do J3Flex; regra do Melhor Envio removida (pendente de outra task).

---

## Validação (APENAS testes impactados pela mudança)

Rodar somente os testes afetados — não a suíte completa:

**Backend** ( Maven, no diretório `backend/` ):
```bash
mvn -q test -Dtest='MelhorEnvioDriverDDTTest,J3FlexDriverFreeShippingDDTTest,ShippingServiceDDTTest,ShippingControllerDDTTest'
```
- `MelhorEnvioDriverDDTTest` → driver alterado (deve passar sem o mock do RuleMatcher).
- Os outros três → garantem que a remoção **não** quebrou o frete grátis do J3Flex, a propagação de threshold e o mapeamento DTO.

**Dashboard** ( no diretório `dashboard/` ):
```bash
npm run typecheck && npm run lint && npx jest src/components/shipping
```

**Loja** ( no diretório `store/` ):
```bash
npm run typecheck && npm run lint && npx jest src/components/FreeShippingBanner src/components/FreeShippingProgress
```

Critérios:
1. Teste novo do banner falha ANTES da mudança (captura o comportamento) e passa DEPOIS.
2. `MelhorEnvioDriverDDTTest` passa sem mock do RuleMatcher.
3. Testes do J3Flex e de propagação continuam verdes (frete grátis do J3Flex intacto).
4. Typecheck/lint limpos (tolerância zero para `any`/`@ts-ignore`).
5. `./pre-push.sh` antes de reportar conclusão (corrigir autonomamente até compilar perfeitamente).

---

## Workflow

1. Criar branch/worktree a partir da `dev`: `fix/remocao-frete-gratis-melhor-envio`
2. Backend: remover lógica do driver → ajustar testes → rodar testes de shipping impactados
3. Dashboard: remover seção de regras → typecheck + lint + testes de shipping
4. Loja: escrever teste do banner (falha) → implementar `return null` (passa) → typecheck + lint + testes
5. Documentação: `MEMORIA.md` + `shipping.md`
6. `./pre-push.sh` → commit atômico → merge na `dev`

---

**Status:** ✅ CONCLUÍDO
