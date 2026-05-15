# Task Board - Correção dos 12 Testes Restantes Dashboard

## Estado Atual (2026-05-15)

Após mergeadas as Tarefas 50–54 e Tarefa 55:
- Suite total: **255/267 passando (95.5%)**, 1 skipped, 11 falhando
- Todas as 11 falhas restantes são em **testes nominalmente "integration"** mas que abusam de `jest.mock('../../services/ProductService')`. Requerem redesign para serem testes de integração reais.

---

## TAREFA 55 - Selectors corretos e mock de unit test ✅ CONCLUÍDA (parcial)

### Branch: `fix/dashboard-products-flow-validation`
### Status: CONCLUÍDA (2026-05-15) — +1 teste corrigido (255/267 passando), 0 regressões

### Correções aplicadas (legítimas, alinhadas com hierarquia)
1. **`ProductIntegrationDDT.test.tsx:465`** — `getAllByTitle('Editar')` → `'Editar variante'`. Componente `VariantsManager.tsx:93` usa `title="Editar variante"`. Match exato corrigido.
2. **`ProductIntegrationDDT.test.tsx:532, 572`** — `getByTestId` → `findByTestId`. Async para esperar render após navegação.
3. **`ProductFlowSimulation.test.tsx`** — `findByText(/Produtos/i)` → `findByRole('heading', {name: 'Produtos'})`. Elimina ambiguidade entre h1 da página e botão "Produtos" do toggle.
4. **`ProductForm.test.tsx` (unit test, mocks legítimos)** — adicionou `imageUrl` + `media` ao mock variant (componente requer mídia para editar variante); adicionou `setLabelText('Título')` para 2ª variante (form limpa após editar).

### Decisões registradas
- **NÃO corrigi** o `ProductForm.tsx:300` (`>=` vs `>`). Há contradição entre `ProductIntegrationDDT.test.tsx` (espera equal válido) e `ProductFormGaps.test.tsx` (espera equal inválido). Sem clarificação de produto sobre a regra correta, mexer no componente quebra o oposto.

---

## TAREFA 56 - Redesenhar testes "integration" para usar backend real ou MSW (PENDENTE)

### Prioridade: BAIXA (testes pré-existentes com defeito arquitetural; não bloqueiam funcionalidades)

### Problema
Os arquivos abaixo se chamam "Integration" mas usam `jest.mock('../../services/ProductService')`, criando uma reimplementação TypeScript fake do backend Java. Isso:
- Não valida o contrato real entre frontend e backend.
- Diverge silenciosamente quando o backend evolui (mock fica obsoleto).
- Os mocks tentam reproduzir lógica de domínio (computar `title` a partir de `mainVariant`, sentinel values em PATCH) — duplicação que sempre vai estar desatualizada.

### Arquivos afetados (11 testes falhando)
- `dashboard/src/pages/products/ProductIntegrationDDT.test.tsx` (9 cenários DDT)
- `dashboard/src/pages/products/ProductIntegrationFlow.test.tsx` (1 teste)
- `dashboard/src/pages/products/ProductFlowSimulation.test.tsx` (1 teste)

### Causa específica das falhas
Após save de produto editado, os testes esperam que o `productStore` mock reflita o título da nova mainVariant. O backend real recomputa `title` em `Product.java:115` (`getMainVariant().getTitle()`), mas o mock só faz `productStore[index] = { ...productStore[index], ...payload }` — não recomputa o title. Resultado: lista mostra título antigo, asserção falha.

### Opções de fix (escolher 1, criar nova task quando alinhado)

#### Opção A — MSW (Mock Service Worker)
- Substituir `jest.mock(ProductService)` por handlers MSW.
- Handlers retornam respostas fixadas a partir de fixtures derivadas dos contratos OpenAPI/Swagger do backend.
- Mantém testes em Jest, mas força-os a respeitar o contrato HTTP real.
- **Esforço:** médio. Adicionar dependência `msw`, escrever ~10 handlers, derivar fixtures.

#### Opção B — Mover para E2E (Playwright)
- Reclassificar os 3 arquivos como E2E e migrar para `tests-e2e/`.
- Rodar com Spring Boot subido em `localhost:8080` (já existem testes Playwright que fazem isso).
- **Esforço:** alto. Reescrever em sintaxe Playwright + assumir overhead de inicializar backend.

#### Opção C — Aceitar status quo
- Manter os 11 testes falhando documentadamente.
- Tratar como dívida técnica conhecida.
- **Esforço:** zero, mas mantém suite vermelha.

### Recomendação
Opção A (MSW). Custo-benefício melhor: mantém Jest, mas trata o frontend como cliente HTTP real do backend.

### Validação após escolha
- Rodar `npx jest --testPathIgnorePatterns='/tests-e2e/'` deve resultar em 266/267 passando (1 skipped).
- Suite ainda deve rodar em <2 min.
