# Task Board - Correção dos 12 Testes Restantes Dashboard

## Estado Atual (2026-05-15)

Após mergeadas as Tarefas 50–55 (incluindo ampliação que removeu mocks dos integration tests):
- Suite total: **255/267 passando (95.5%)**, 1 skipped, **11 falhando**
- Worktrees antigos `fix/dashboard-param-rename-tests`, `fix/dashboard-tests-auth`, `fix-e2e-tests-login` foram deletados.
- Os 11 testes restantes ficam em 3 arquivos "integration" que tiveram seus `jest.mock(...)` removidos. Continuam falhando porque o `setupTests.ts` global ainda intercepta `api/axios` retornando `{ data: {} }` — sem dados reais do backend (ou MSW), o componente nunca encontra produtos/categorias na tela.

---

## TAREFA 55 - Selectors corretos, mock de unit test e remoção de mocks integration ✅ CONCLUÍDA

### Branches mergeadas em dev:
- `fix/dashboard-products-flow-validation` — selectors + mock de unit test (+1 teste corrigido)
- `fix/task55-remove-integration-mocks` — remoção de jest.mock dos 3 arquivos integration

### Status: CONCLUÍDA (2026-05-15) — +1 teste corrigido, 0 regressões, 11 falhas pré-existentes documentadas

### Correções aplicadas
1. Selectors alinhados com markup real (`'Editar variante'`, `findByRole('heading')`, `findByTestId` async).
2. Mock variant em ProductForm unit test corrigido (com `media` + `Título` para 2ª variante).
3. **Removidos `jest.mock(...)` dos 3 arquivos integration** — não eram testes de integração genuínos, apenas reimplementação TS do backend Java.

---

## TAREFA 56 - Redesenhar 3 testes "integration" para usar backend real ou MSW (PENDENTE)

### Prioridade: BAIXA (testes pré-existentes; 11 falhas conhecidas e documentadas)

### Lista atualizada das falhas (11 testes — sem novas falhas após remoção de mocks)

| # | Arquivo | Teste | Linha | Motivo |
|---|---|---|---|---|
| 1 | `ProductIntegrationDDT.test.tsx` | Cenário: Troca de Pai (PATCH) | 544 | `findByText(/Adicionar Produto/i)` — texto não existe (componente usa "Novo Produto"). Sem service mock, lista de produtos fica vazia. |
| 2 | `ProductIntegrationDDT.test.tsx` | Cenário: SKU Duplicado Local | 544 | Mesmo motivo: lista vazia + texto incorreto. |
| 3 | `ProductIntegrationDDT.test.tsx` | Cenário: Limpeza de Preço Original (PATCH sentinel 0) | 408 | `getByTestId("variants-list")` não encontrado — variant nunca foi adicionada porque `CategoryService.getAll` retorna vazio sem mock; categoria obrigatória bloqueia save de variant. |
| 4 | `ProductIntegrationDDT.test.tsx` | Cenário: Limpeza de Descrição (PATCH null) | 408 | Mesmo bloqueio por categoria. |
| 5 | `ProductIntegrationDDT.test.tsx` | Cenário: Limpeza de Cor e Tamanho (PATCH null) | 408 | Mesmo bloqueio. |
| 6 | `ProductIntegrationDDT.test.tsx` | Cenário: Update em Massa (Preço, Desc, Cor) | 408 | Mesmo bloqueio. |
| 7 | `ProductIntegrationDDT.test.tsx` | Cenário: Sanitização XSS na Descrição | 408 | Mesmo bloqueio. |
| 8 | `ProductIntegrationDDT.test.tsx` | Cenário: Variante Principal Inválida | 544 | Lista vazia. |
| 9 | `ProductIntegrationDDT.test.tsx` | Cenário: Alteração Manual de Estoque | 408 | Mesmo bloqueio por categoria. |
| 10 | `ProductIntegrationFlow.test.tsx` | should validate full simulation: Create -> Edit -> Swap Parent | — | `findByText(/Adicionar Variante/i)` — texto não existe (botão real é "Adicionar à Lista"). Form não conseguiu carregar dados de provedores/categorias. |
| 11 | `ProductFlowSimulation.test.tsx` | should validate full simulation: Create -> Edit -> Empty Check -> Add New | — | `getByTitle('Editar')` não encontrado — lista de produtos está vazia (sem ProductService mock e sem backend). |

### Causa raiz comum
O `setupTests.ts:14` intercepta o módulo `api/axios` retornando `Promise.resolve({ data: {} })` para todos os métodos. Isso significa:
- `ProductService.getAll()` → `{}` → `data.content` é `undefined` → lista vazia
- `CategoryService.getAll()` → `{}` → `data` não é array → categoria não disponível no select
- `AdminProviderService.listProviders()` → `{}` → providers vazios
- Form não consegue prosseguir porque dependências de domínio (categorias, providers) não existem

### Opções de fix

**A — MSW (recomendado):** Handlers HTTP que respondem com fixtures derivadas do contrato OpenAPI do backend. Mantém tudo em Jest.

**B — Backend real:** Subir Spring Boot em CI/local antes de rodar Jest. Custo: 30-60s de inicialização por suite.

**C — Mover para Playwright (E2E):** Reescrever em sintaxe Playwright contra backend real. Já temos infraestrutura E2E em `tests-e2e/`.

### Validação esperada após TAREFA 56
- Suite: 266/267 passando (1 skipped). 0 falhas.
- Tempo de suite Jest pura: < 2 min.
