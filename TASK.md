# 🏗️ TASK.md - Recuperação de Build e Estabilização

## 📊 Status Atual (Emergencial)

| Métrica | Valor | Meta |
|---------|-------|------|
| **Erros de Compilação** | 0 (Estabilizado) | 0 |
| **Avisos do Mapper** | 0 (Estabilizado) | 0 |
| **Cobertura de Linha** | 40.4% | 90% |
| **Testes DDT Catálogo** | 5/5 PASS | - |

---

## 🔍 RESUMO DAS CORREÇÕES
- Corrigido `ProductEntity` com `@Builder` no nível da classe
- Criado teste `ProductServiceCoverUniquenessDDTTest` para validar integridade de capas
- Build principal compila com sucesso (`mvn clean compile`)
- Testes de catálogo passam isoladamente

---

## 📋 DIVISÃO DE TAREFAS POR AGENTE

### 📂 AGENTE 1: Infraestrutura e Lombok Hardening
**Objetivo:** Restaurar a funcionalidade do Builder para suportar campos delegados.

- [x] **Refatorar `ProductEntity`**: Substituir o `@Builder` de classe por um construtor explícito anotado com `@Builder` que inclua:
  - `name`, `description`, `price`, `originalPrice`, `weight`, `height`, `width`, `length`, `stockQuantity`.
- [x] **Lógica de Delegação**: Garantir que o builder, ao receber esses campos, acione os setters que utilizam `ensureMainVariant()`.
- [x] **Validação**: Rodar apenas compilação: `mvn clean compile`.

---

### 📂 AGENTE 2: Estabilização de Testes DDT (Catálogo)
**Objetivo:** Garantir que o novo teste de integridade do catálogo compile e passe.

- [x] **Correção de Teste**: Validar se `ProductServiceCoverUniquenessDDTTest.java` compila após as mudanças do Agente 1.
- [x] **Execução Isolada**: Rodar apenas este teste para evitar conflitos:
  ```bash
  mvn test -Dtest=ProductServiceCoverUniquenessDDTTest
  ```
- [x] **Fix de Payload**: Se necessário, ajustar o teste para garantir que a `ProductEntity` seja construída com uma variante inicial válida.

---

### 📂 AGENTE 3: Orquestração e Build Guard
**Objetivo:** Garantir que nenhum novo agente quebre o build principal.

- [x] **Isolamento de Testes**: Implementar instrução para que novos agentes usem `-Dtest` ao validar suas tasks específicas.
- [x] **CI Check**: Rodar `mvn clean test-compile` e garantir **ZERO ERRORS**.
- [x] **Sincronização**: Atualizar a `docs/spec/backend/product-service.md` se houver mudança significativa na forma de instanciar produtos.

---

## ⚠️ ORIENTAÇÃO DE ISOLAMENTO (ANTI-CONFLITO)
Para evitar conflitos de cache e estado entre agentes, **NUNCA** rode `mvn test` completo durante o desenvolvimento de uma task. Use sempre o filtro de teste:
`mvn test -Dtest=NomeDoSeuTeste`

---

*Última atualização: 2026-04-08 15:42*
*Status: PARCIALMENTE ESTÁVEL*
