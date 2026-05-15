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

---

# Feature: Avaliações (Reviews) Admin na ProductForm do Dashboard

## Objetivo
Permitir que o admin crie e gerencie avaliações (reviews) diretamente na página de criação/edição de produtos do Dashboard, com formulário para nome do comprador, rating estrelas, comentário e upload de imagens (até 3).

## Decisões de Design (Aprovadas pelo Usuário)
1. **Reviews são ligados ao PRODUTO** (`product_id`), NÃO à variante — consistente em DB, backend e frontend store.
2. **Reviews criados pelo admin são automaticamente APROVADOS** (`status=APPROVED`) — admin é o moderador.
3. **Permitido na criação E edição** do produto — na criação, salva produto primeiro, depois reviews em sequência.
4. **Upload de imagens** — até 3 imagens por review, mesmo limite da store.
5. **Reviews admin terão `userId=null` e `orderId=null`** — ambos nullable no DB.
6. **Campo `userName`** — mapeado diretamente na coluna `user_name` da tabela `reviews` (correção de mapeamento, NÃO fallback).
7. **Campo `userPhotoUrl`** — requer migration para adicionar coluna `user_photo_url` na tabela `reviews` + mapeamento no entity.
8. **Campo `userEmail`** — NÃO será usado nesta feature (não é exibido na store).
9. **Tudo ou nada** — se qualquer review falhar ao salvar, o produto inteiro falha (rollback). Não aceitar entrega pela metade.

## Correções de Alinhamento Necessárias (Pré-requisitos)
### C1 - ReviewEntity: mapear `user_name` (coluna já existe no DB)
A coluna `user_name VARCHAR(255)` existe na tabela `reviews` (V1__init_schema.sql:531) mas **NÃO está mapeada** no `ReviewEntity.java`. O `ReviewPersistenceMapper.toDomain()` resolve `userName` via `entity.getUser().getName()` — isso quebra quando `userId=null` (reviews admin). **Correção:** adicionar campo `userName` no entity, mapear para a coluna `user_name`, e usar `entity.getUserName()` no mapper.

### C2 - Migration: adicionar `user_photo_url`
A tabela `reviews` **NÃO tem** a coluna `user_photo_url`. O domínio `Review.java` tem esse campo. **Correção:** criar migration `V58__add_user_photo_url_to_reviews.sql` adicionando `user_photo_url VARCHAR(512)` na tabela `reviews`, e mapear no `ReviewEntity.java`.

### C3 - ReviewEntity: mapear `user_photo_url`
Após migration C2, adicionar campo `userPhotoUrl` no `ReviewEntity.java` mapeado para a coluna `user_photo_url`, e atualizar o `ReviewPersistenceMapper` para mapear bidirecionalmente.

---

## TAREFA 1 - Backend: criar endpoint admin para criar review + corrigir mapeamento ReviewEntity

### Branch sugerida: `feature/admin-create-review-backend`
### Worktree: `../feature-admin-create-review-backend`

### Prioridade: ALTA (bloqueia tarefas 2-5)

### ⚠️ AUTORIZAÇÃO NECESSÁRIA
Esta tarefa modifica o BACKEND (entity, mapper, service, controller, migration).

### Descrição
Criar o fluxo completo no backend para que o dashboard admin possa criar reviews sem validação de elegibilidade (pedido/produto), além de corrigir o alinhamento entre DB, entity e domínio.

### Sub-tarefas

#### 1.1 - Migration: adicionar `user_photo_url` à tabela `reviews`
Criar arquivo `backend/src/main/resources/db/migration/V58__add_user_photo_url_to_reviews.sql`:
```sql
ALTER TABLE reviews ADD COLUMN user_photo_url VARCHAR(512);
```

#### 1.2 - ReviewEntity: mapear `userName` e `userPhotoUrl`
Arquivo: `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/review/ReviewEntity.java`

Adicionar campos:
```java
@Column(name = "user_name")
private String userName;

@Column(name = "user_photo_url")
private String userPhotoUrl;
```
Adicionar getters/setters correspondentes.

#### 1.3 - ReviewPersistenceMapper: atualizar mapeamento bidirecional
Arquivo: `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/review/mapper/ReviewPersistenceMapper.java`

**`toDomain()`:** Usar `entity.getUserName()` e `entity.getUserPhotoUrl()` diretamente.

**`toEntity()`:** Mapear `domain.getUserName()` → `entity.setUserName()` e `domain.getUserPhotoUrl()` → `entity.setUserPhotoUrl()`.

#### 1.4 - ReviewService: criar método `createAdminReview`
Arquivo: `backend/src/main/java/com/atelie/ecommerce/application/service/review/ReviewService.java`

Novo método:
```java
/**
 * Creates a review by admin without eligibility validation (no order/user required).
 * Review is automatically APPROVED.
 *
 * @param productId   the product being reviewed
 * @param userName    the buyer's name to display
 * @param userPhotoUrl the buyer's photo URL (nullable)
 * @param rating      star rating 1-5
 * @param comment     review text (max 300 chars, truncated if longer)
 * @param mediaUrls   list of image URLs (max 3)
 * @return the created Review (always APPROVED)
 */
@Transactional
public Review createAdminReview(UUID productId, String userName, String userPhotoUrl,
                                Integer rating, String comment, List<String> mediaUrls) {
    // Validações:
    // - rating entre 1 e 5
    // - productId não nulo
    // - mediaUrls máximo 3 itens
    // - comment truncado em 300 chars se exceder
    // Cria Review com:
    // - id = UUID.randomUUID()
    // - userId = null
    // - orderId = null
    // - approved = true (APPROVED)
    // - createdAt = LocalDateTime.now()
}
```

#### 1.5 - AdminCreateReviewRequest DTO
Criar arquivo: `backend/src/main/java/com/atelie/ecommerce/application/dto/admin/AdminCreateReviewRequest.java`

```java
/**
 * DTO for admin creating a review on behalf of a customer.
 *
 * @param productId   required, UUID of the product
 * @param userName    required, buyer display name
 * @param userPhotoUrl optional, buyer photo URL
 * @param rating      required, 1-5
 * @param comment     optional, max 300 chars
 * @param mediaUrls   optional, max 3 image URLs
 */
public record AdminCreateReviewRequest(
    @NotNull UUID productId,
    @NotBlank String userName,
    String userPhotoUrl,
    @NotNull @Min(1) @Max(5) Integer rating,
    @Size(max = 300) String comment,
    @Size(max = 3) List<String> mediaUrls
) {}
```

#### 1.6 - AdminReviewController: adicionar endpoint POST
Arquivo: `backend/src/main/java/com/atelie/ecommerce/api/admin/AdminReviewController.java`

```java
/**
 * Creates a new review as admin (auto-approved, no order required).
 *
 * @param request the review creation data
 * @return 201 Created with the created ReviewResponse
 */
@PostMapping
@PreAuthorize("hasRole('ADMIN')")
public ResponseEntity<ReviewResponse> createReview(@Valid @RequestBody AdminCreateReviewRequest request) {
    Review review = reviewService.createAdminReview(
        request.productId(), request.userName(), request.userPhotoUrl(),
        request.rating(), request.comment(), request.mediaUrls()
    );
    ReviewResponse response = fetchDetailsAndMap(review);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
}
```

#### 1.7 - Garantir que userName/userPhotoUrl são salvos na coluna
Quando `createAdminReview` cria o Review domain com `userName` e `userPhotoUrl`, o `toEntity()` deve persistir esses valores nas colunas `user_name` e `user_photo_url`.

### Validação
- `mvn clean compile` — zero erros
- `mvn test -Dtest="*Review*Test"` — todos passando

### Regras
- Padrão camelCase, nomes ≥4 chars (exceções: `sku`, `url`, `cep`, `api`, `cpf`, `cnpj`, `gtin`).
- Comentar cada função com seu propósito, parâmetros e retorno.
- Criar worktree `../feature-admin-create-review-backend` + branch a partir de `dev`.
- Solicitar autorização antes de mergear em `dev`.

---

## TAREFA 2 - Dashboard: tipos + ReviewService.createReview ✅ CONCLUÍDA

### Branch sugerida: `feature/dashboard-review-service-create`
### Worktree: `../feature-dashboard-review-service-create`

### Prioridade: ALTA (bloqueia tarefas 3-5, depende da tarefa 1)

### Status: CONCLUÍDA (2026-05-15) — Mergeada em dev, worktree e branch removidos

### Correções aplicadas
1. `createReview()` — POST `/admin/reviews` com params: productId, userName, rating, comment?, mediaUrls?, userPhotoUrl?.
2. `getProductReviews(productId)` — GET `/catalog/reviews/product/${productId}` retornando array de reviews.
3. Interface `Review` confirmada com campos `userName?`, `userPhotoUrl?`, `mediaUrls?` alinhados.
4. `npx tsc --noEmit` — zero erros TypeScript.

---

## TAREFA 3 - Dashboard: componente ProductReviewForm

### Branch sugerida: `feature/dashboard-product-review-form`
### Worktree: `../feature-dashboard-product-review-form`

### Prioridade: MÉDIA (depende da tarefa 2)

### Status: ✅ CONCLUÍDA (2026-05-15) — Componentes criados, TypeScript zero erros, mergeada em dev

### Correções aplicadas
1. `StarRatingInput.tsx` — componente reutilizável com a11y (role="radiogroup", aria-label, focus ring).
2. `ProductReviewForm.tsx` — formulário completo: nome do comprador, rating estrelas (1-5), comentário (300 max chars com contador), upload de imagens (max 3 com preview), validação de estado, botão "Adicionar Avaliação".
3. Segui ui-ux.md: mobile-first, Tailwind CSS, reutilização de `Button` e `AlertTriangle`, sem estilos inline.

### Descrição
Criar o componente `ProductReviewForm` com: nome do comprador, rating estrelas (1-5), comentário (máx 300 chars), upload de imagens (máx 3).

### Design de Referência
- `store/src/components/ReviewForm.tsx` — referência de rating + upload
- `dashboard/src/components/products/MediaGallery.tsx` — padrão de upload
- `ui-ux.md` — mobile-first, reutilizar componentes ui, sem estilos inline

### Sub-tarefas

#### 3.1 - Criar ProductReviewForm
Arquivo: `dashboard/src/components/products/ProductReviewForm.tsx`

Props:
```typescript
interface ProductReviewFormProps {
  onSubmit: (review: PendingReview) => void;
  isSubmitting?: boolean;
}

interface PendingReview {
  userName: string;
  rating: number;
  comment: string;
  mediaFiles: File[]; // máximo 3
  userPhotoUrl?: string;
}
```

UI: input nome, stars rating (1-5), textarea comentário com contador (300 max), upload até 3 imagens com preview, botão "Adicionar Avaliação".

#### 3.2 - Criar StarRatingInput se necessário
Arquivo: `dashboard/src/components/ui/StarRatingInput.tsx` — componente reutilizável de estrelas clicáveis.

### Validação
- `npx tsc --noEmit` — zero erros

### Regras
- Seguir ui-ux.md: mobile-first, reutilizar `src/components/ui/`, sem estilos inline, feedback de estado, a11y.

---

## TAREFA 4 - Dashboard: componente ProductReviewList

### Branch sugerida: `feature/dashboard-product-review-list`
### Worktree: `../feature-dashboard-product-review-list`

### Prioridade: MÉDIA (depende da tarefa 2)

### Status: ✅ CONCLUÍDA (2026-05-15) — Componente criado, TypeScript zero erros, mergeado em dev

### Correções aplicadas
1. `ProductReviewList.tsx` — componente para exibir reviews com nome, estrelas, data, comentário, thumbnails, badge "Aprovada" e botão de excluir.
2. Empty state quando não há reviews.
3. Segui ui-ux.md: mobile-first, Tailwind CSS, reutilização de ícones (Star, Trash2, Loader2).

### Descrição
Criar o componente `ProductReviewList` para exibir reviews existentes do produto com opção de excluir.

### Sub-tarefas

#### 4.1 - Criar ProductReviewList
Arquivo: `dashboard/src/components/products/ProductReviewList.tsx`

Props:
```typescript
interface ProductReviewListProps {
  reviews: Review[];
  onDelete: (reviewId: string) => void;
  deletingId?: string | null;
}
```

UI: para cada review — nome, estrelas, data formatada, comentário, thumbnails das imagens, badge "Aprovada", botão "Excluir". Empty state quando não há reviews.

### Validação
- `npx tsc --noEmit` — zero erros

### Regras
- Seguir ui-ux.md.

---

## TAREFA 5 - Dashboard: integrar avaliações na ProductForm ✅ CONCLUÍDA

### Branch sugerida: `feature/dashboard-productform-reviews`
### Worktree: `../feature-dashboard-productform-reviews`

### Prioridade: ALTA (depende das tarefas 1-4)

### Status: CONCLUÍDA (2026-05-15) — Mergeada em dev, worktree e branch removidos

### Descrição
Adicionar a 4ª seção accordion "Avaliações" na ProductForm com integração dos componentes Form e List, com fluxo "tudo ou nada".

### Correções aplicadas
1. `ProductReviewForm.tsx` — formulário completo com nome do comprador, rating estrelas (1-5), comentário (300 max chars), upload de imagens (max 3 com preview), validação de estado.
2. `ProductReviewList.tsx` — lista de reviews existentes com nome, estrelas, data formatada, comentário, thumbnails, badge "Aprovada", botão de excluir.
3. `ProductForm.tsx` — nova seção "Avaliações" no accordion, carregamento de reviews em modo edição via `ReviewService.getProductReviews`, fluxo "tudo ou nada" no submit (produto salvo primeiro, depois reviews sequencialmente).
4. `ReviewService.ts` — mantido da versão dev (já tinha `createReview`, `getProductReviews`, `deleteReview`).

### Sub-tarefas

#### 5.1 - Adicionar estado reviews e pendingReviews
```typescript
const [reviews, setReviews] = useState<Review[]>([]);
const [pendingReviews, setPendingReviews] = useState<PendingReview[]>([]);
```

#### 5.2 - Adicionar accordion "Avaliações"
Após seção de Variantes, adicionar nova seção com `openSections.reviews`.

#### 5.3 - Carregar reviews existentes (modo edição)
No `loadProduct`, após carregar produto: `ReviewService.getProductReviews(productId)`.

#### 5.4 - Fluxo "tudo ou nada" no onSubmit
**Criação:** produto → ID → reviews sequencial → se um falha, erro e não navega.
**Edição:** patch produto → reviews sequencial → se um falha, erro.

#### 5.5 - Handlers
- `handleDeleteReview(reviewId)` — deleta no backend e atualiza estado local
- `handleAddReview(pendingReview)` — adiciona à lista pendente

### Validação
- `npx tsc --noEmit` — zero erros
- Testes existentes continuam passando

### Regras
- Princípio "tudo ou nada": se qualquer review falhar, informar erro e não navegar.
- Seguir ui-ux.md.

---

## Ordem de Execução
1. **Tarefa 1** (Backend) — ALTA, sem dependências
2. **Tarefa 2** (Dashboard Service) — ALTA, depende da 1
3. **Tarefa 3** (ProductReviewForm) — MÉDIA, depende da 2
4. **Tarefa 4** (ProductReviewList) — MÉDIA, depende da 2 (paralelo com 3)
5. **Tarefa 5** (ProductForm integration) — ALTA, depende de todas

## Impacto na Store
- **Nenhuma mudança necessária**. A store já exibe reviews via `GET /api/catalog/reviews/product/{productId}`. Reviews criados como APPROVED aparecen automaticamente.

---

# 🎯 FEATURE: Refatoração e Expansão dos Testes E2E Playwright (Dashboard)

## Objetivo
Adotar formalmente o padrão **3 camadas de teste** (Unit Jest / Integration MSW / E2E Playwright) e refatorar/expandir os 20 specs E2E existentes em `dashboard/tests-e2e/` para que cada um:

1. Siga o padrão DDT documentado em `.agents/skills/ddt.md` (matriz tipada com `scenarioId`, `description`, `securityLevel`).
2. Cubra explicitamente os vetores de ataque mínimos: XSS, SQL injection, RBAC, falha de autenticação, isolamento de tenant, boundary values.
3. Use `realLogin` de `auth-helpers.ts` (sem mocks de rede).
4. Documente cenários no header com descrição estruturada.

## Auditoria Realizada (2026-05-15)

| Spec | Tests | Cenários DDT | Cenários Security | Lacuna |
|---|---|---|---|---|
| auth | 11 | 61 | 5 | OK (referência) |
| catalog | 16 | 106 | 10 | OK |
| orders | 11 | 69 | 21 | OK (gold standard) |
| settings-pages | 28 | 72 | 4 | Expandir security |
| blog | 18 | 57 | 7 | Adicionar XSS em editor rich text |
| crm | 14 | 37 | 2 | Expandir security |
| fiscal | 14 | 48 | 8 | OK |
| marketing-email | 14 | 36 | 0 | **Crítico — zero security** |
| staff-notifications | 13 | 48 | 7 | OK |
| abandoned-cart | 11 | 43 | 4 | Expandir security |
| audit | 9 | 42 | 2 | Expandir security |
| team | 9 | 48 | 9 | OK |
| affiliates | 8 | 50 | 5 | OK |
| configs | 8 | 42 | 12 | OK |
| subscriptions | 8 | 44 | 5 | OK |
| favorites-ranking | 10 | 42 | 7 | OK |
| marketing-content | 7 | 52 | 5 | OK |
| integrations | 7 | 35 | 0 | **Crítico — zero security** |
| automations | 5 | 0 | 0 | **Crítico — sem padrão DDT** |
| stock-alerts | 4 | 34 | 5 | OK |

## Princípios das Tarefas

⚠️ **REGRA ESTRITA: NENHUMA TAREFA DEPENDE DE OUTRA PARA SER VALIDADA.**

Cada tarefa abaixo:
- Modifica **um único arquivo** `.spec.ts` (exceto E.07 que cria um novo).
- É validada **isoladamente** com `npx playwright test tests-e2e/<nome>.spec.ts`.
- Pode ser executada por agentes diferentes em paralelo, em worktrees independentes.
- Critério de aceitação: 100% dos cenários novos passando + cenários existentes preservados.
- Pré-requisito comum: backend Spring Boot rodando em `localhost:8080` e frontend Vite em `localhost:3000` (resolvido por `playwright.config.ts:webServer`).
- Padrão DDT obrigatório (ver `.agents/skills/ddt.md`).

---

## TAREFA E.01 - Refatorar `automations.spec.ts` para padrão DDT

### Branch sugerida: `feature/e2e-automations-ddt`
### Worktree: `../feature-e2e-automations-ddt`
### Prioridade: ALTA (único arquivo sem padrão DDT)

### Descrição
O arquivo atual tem 3 testes raw sem matriz DDT. Refatorar adicionando interface tipada e matriz mesmo para placeholder ("Em Construção").

### Mudanças
1. Adicionar interface `AutomationsScenario` com `scenarioId`, `description`, `securityLevel`, `expectedComponents: string[]`.
2. Criar matriz `automationsMatrix` com cenários:
   - `AU01` Carrega placeholder "Em Construção" (LOW)
   - `AU02` Ícone Zap visível (LOW)
   - `AU03` ADMIN acessa página (MEDIUM, RBAC)
   - `AU04` Usuário deslogado é redirecionado para `/login` (HIGH)
   - `AU05` Tentativa de bypass por URL com role insuficiente retorna 403/redirect (CRITICAL)
3. Loop `for (const scenario of automationsMatrix)` gerando `test()`.

### Validação independente
```bash
cd ../feature-e2e-automations-ddt && npx playwright test tests-e2e/automations.spec.ts
```
Aceitação: ≥5 testes passando, todos com `scenarioId`/`securityLevel`.

---

## TAREFA E.02 - Adicionar matriz security a `marketing-email.spec.ts`

### Branch sugerida: `feature/e2e-marketing-email-security`
### Worktree: `../feature-e2e-marketing-email-security`
### Prioridade: ALTA (zero cobertura security atual)

### Cenários a adicionar (mínimo 6)
- `SEC01` XSS no campo "Assunto" da newsletter (CRITICAL).
- `SEC02` XSS no corpo HTML do email (CRITICAL).
- `SEC03` SQL injection no filtro de segmentação por email (CRITICAL).
- `SEC04` OPERATOR não consegue enviar campanha em massa (HIGH, RBAC).
- `SEC05` Tentativa de enviar email para destinatário de outro tenant (CRITICAL, isolamento).
- `SEC06` Validação de boundary: assunto vazio + assunto com 1000+ chars (MEDIUM).

### Validação independente
```bash
cd ../feature-e2e-marketing-email-security && npx playwright test tests-e2e/marketing-email.spec.ts
```
Aceitação: ≥20 testes (14 originais + 6 novos), todos passando.

---

## TAREFA E.03 - Adicionar matriz security a `integrations.spec.ts`

### Branch sugerida: `feature/e2e-integrations-security`
### Worktree: `../feature-e2e-integrations-security`
### Prioridade: ALTA (zero cobertura security atual; lida com chaves de API)

### Cenários a adicionar (mínimo 6)
- `SEC01` Chave de API não é exposta no DOM após salvar (CRITICAL).
- `SEC02` XSS no campo "Nome da Integração" (HIGH).
- `SEC03` OPERATOR/MANAGER não pode editar credenciais (HIGH, RBAC — só ADMIN).
- `SEC04` Tentativa de salvar credencial de outro tenant via DevTools/network (CRITICAL).
- `SEC05` Audit log é gravado para toda mudança em chaves de API (HIGH).
- `SEC06` Boundary: chave vazia, chave com caracteres inválidos, chave com 10000+ chars.

### Validação independente
```bash
cd ../feature-e2e-integrations-security && npx playwright test tests-e2e/integrations.spec.ts
```
Aceitação: ≥13 testes, todos passando.

---

## TAREFA E.04 - Expandir security em `audit.spec.ts`

### Branch sugerida: `feature/e2e-audit-security-expand`
### Worktree: `../feature-e2e-audit-security-expand`
### Prioridade: MÉDIA (módulo de auditoria deveria ser referência security)

### Cenários a adicionar (mínimo 5)
- `SEC01` Usuário não-ADMIN não acessa `/audit` (HIGH, RBAC).
- `SEC02` Tentativa de filtrar audit log por SQL injection no campo "ator" (CRITICAL).
- `SEC03` Tentativa de excluir/modificar entrada de audit log via API (CRITICAL — log é append-only).
- `SEC04` Audit log de outro tenant não aparece na busca (CRITICAL, isolamento).
- `SEC05` Export CSV não vaza tokens/senhas em campo `metadata` (HIGH).

### Validação independente
```bash
cd ../feature-e2e-audit-security-expand && npx playwright test tests-e2e/audit.spec.ts
```
Aceitação: ≥14 testes, todos passando.

---

## TAREFA E.05 - Expandir security em `crm.spec.ts`

### Branch sugerida: `feature/e2e-crm-security-expand`
### Worktree: `../feature-e2e-crm-security-expand`
### Prioridade: MÉDIA (CRM contém PII de clientes)

### Cenários a adicionar (mínimo 5)
- `SEC01` XSS em campo "Nome" do contato (CRITICAL).
- `SEC02` SQL injection em busca de contato por CPF (CRITICAL).
- `SEC03` Validação de CPF — CPFs inválidos rejeitados (HIGH).
- `SEC04` PII (CPF/email) é mascarada na listagem para roles não-ADMIN (HIGH).
- `SEC05` Tentativa de acessar `/crm/contact/<uuid-de-outro-tenant>` retorna 404/403 (CRITICAL).

### Validação independente
```bash
cd ../feature-e2e-crm-security-expand && npx playwright test tests-e2e/crm.spec.ts
```
Aceitação: ≥19 testes, todos passando.

---

## TAREFA E.06 - Expandir security em `abandoned-cart.spec.ts`

### Branch sugerida: `feature/e2e-abandoned-cart-security`
### Worktree: `../feature-e2e-abandoned-cart-security`
### Prioridade: MÉDIA

### Cenários a adicionar (mínimo 4)
- `SEC01` Email do cliente é mascarado/parcial em listagem para roles não-ADMIN (HIGH).
- `SEC02` Tentativa de listar carrinhos de outro tenant (CRITICAL).
- `SEC03` Reenvio manual de email de recuperação tem rate limit (MEDIUM, abuso).
- `SEC04` URL de recuperação tem token assinado e expirável (HIGH).

### Validação independente
```bash
cd ../feature-e2e-abandoned-cart-security && npx playwright test tests-e2e/abandoned-cart.spec.ts
```
Aceitação: ≥15 testes, todos passando.

---

## TAREFA E.07 - Expandir security em `settings-pages.spec.ts`

### Branch sugerida: `feature/e2e-settings-security-expand`
### Worktree: `../feature-e2e-settings-security-expand`
### Prioridade: MÉDIA (28 testes mas só 4 security)

### Cenários a adicionar (mínimo 6)
- `SEC01` Apenas ADMIN pode editar settings críticos (RBAC, HIGH).
- `SEC02` Mudança de setting é registrada em audit log (HIGH).
- `SEC03` XSS em campo "Nome da Loja" / "Descrição" (CRITICAL).
- `SEC04` Configuração de webhook URL valida formato e não aceita `file://` ou `localhost` (HIGH).
- `SEC05` Boundary: settings com valor numérico fora do range (taxas negativas, percentuais > 100%).
- `SEC06` Settings de outro tenant não são visíveis/editáveis (CRITICAL).

### Validação independente
```bash
cd ../feature-e2e-settings-security-expand && npx playwright test tests-e2e/settings-pages.spec.ts
```
Aceitação: ≥34 testes, todos passando.

---

## TAREFA E.08 - Criar `products.spec.ts` substituindo testes Jest "integration" mortos

### Branch sugerida: `feature/e2e-products-flow`
### Worktree: `../feature-e2e-products-flow`
### Prioridade: ALTA (resolve as 11 falhas pré-existentes da TAREFA 56)

### Descrição
As 11 falhas atuais em `ProductIntegrationDDT.test.tsx`, `ProductIntegrationFlow.test.tsx` e `ProductFlowSimulation.test.tsx` (em Jest) só passariam com mocks fakes ou com MSW + redesign. Migrar os cenários relevantes para E2E Playwright num novo arquivo `tests-e2e/products.spec.ts`.

### Cenários a portar (mínimo 12)
- `T01` Criar produto simples (LOW)
- `T02` Editar produto e trocar variante principal (MEDIUM)
- `T03` SKU duplicado local rejeitado (MEDIUM)
- `T04` Limpeza de preço original via PATCH sentinel (MEDIUM)
- `T05` Limpeza de descrição/cor/tamanho (MEDIUM)
- `T06` Atualização em massa de variant (LOW)
- `T07` Alteração manual de estoque (MEDIUM)
- `SEC01` XSS em descrição de variant (CRITICAL)
- `SEC02` SKU global duplicado (409 backend) (HIGH)
- `SEC03` ADMIN cria produto, OPERATOR não consegue (HIGH, RBAC)
- `SEC04` Variante principal de outro produto rejeitada (HIGH)
- `BV01` Title 255+ chars (boundary)

### Após implementação
- Após validação, deletar os 3 arquivos Jest mortos: `ProductIntegrationDDT.test.tsx`, `ProductIntegrationFlow.test.tsx`, `ProductFlowSimulation.test.tsx`.
- Suite Jest deve ficar com 0 falhas.

### Validação independente
```bash
cd ../feature-e2e-products-flow && npx playwright test tests-e2e/products.spec.ts
cd /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard && npx jest --testPathIgnorePatterns='/tests-e2e/'
```
Aceitação: ≥12 testes E2E passando + 0 falhas Jest.

---

## TAREFA E.09 - Estender `auth-helpers.ts` com helpers RBAC + isolamento de tenant

### Branch sugerida: `feature/e2e-auth-helpers-rbac`
### Worktree: `../feature-e2e-auth-helpers-rbac`
### Prioridade: ALTA (habilita qualidade superior para E.01-E.08)

### Adicionar helpers
```typescript
/**
 * Login como role específica. Usuários de teste já existem no DB seed.
 * @param page Playwright page
 * @param role Uma das roles disponíveis no sistema
 */
export async function loginAsRole(page: Page, role: 'ADMIN' | 'MANAGER' | 'OPERATOR' | 'CUSTOMER'): Promise<void>;

/**
 * Login como ADMIN de um tenant específico (multi-tenancy).
 */
export async function loginAsTenantAdmin(page: Page, tenantId: string): Promise<void>;

/**
 * Tenta acessar uma rota e retorna o que aconteceu (success/redirect/forbidden).
 */
export async function attemptAccessRoute(page: Page, route: string): Promise<'allowed' | 'redirected_login' | 'forbidden'>;

/**
 * Credenciais de teste para cada role. Devem existir no seed do backend.
 */
export const TEST_USERS = {
  ADMIN: { email: 'admin@atelie.com', password: '123456' },
  MANAGER: { email: 'manager@atelie.com', password: '123456' },
  OPERATOR: { email: 'operator@atelie.com', password: '123456' },
  CUSTOMER: { email: 'customer@atelie.com', password: '123456' },
} as const;
```

### Pré-requisito de DB seed
Garantir que existem usuários de teste para cada role + 2 tenants distintos no seed `data.sql` ou migration de testes.

### Validação independente
```bash
cd ../feature-e2e-auth-helpers-rbac && npx playwright test tests-e2e/auth.spec.ts
```
Aceitação: helpers exportados, build passa, `auth.spec.ts` continua verde, smoke test com cada role passa.

---

## Ordem de Execução

⚠️ **NENHUMA tarefa depende de outra para ser validada** (regra estrita do usuário).

Recomendação operacional (não bloqueante):
- **E.09 (helpers RBAC)** primeiro acelera qualidade das demais, mas E.01-E.08 podem ser iniciadas em paralelo aceitando login só como ADMIN inicialmente.
- Demais tarefas (E.01-E.08): paralelizáveis, sem dependências entre si.
- Cada agente: 1 worktree, 1 branch, 1 arquivo modificado, validação isolada.

## Validação Final do Refactor (opcional, integradora)
Após todas as TAREFAS E.01-E.09 mergeadas:
- `npx playwright test` — todos os ≈190+ testes passando.
- Cada spec tem matriz DDT + ≥5 cenários security (exceto specs já em conformidade).
- 0 falhas em Jest após remoção dos 3 arquivos mortos (TAREFA E.08).
