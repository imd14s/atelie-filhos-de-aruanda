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

---

# 🛒 FEATURE: Google Shopping Feed — Indexação de Produtos

## Objetivo
Implementar um endpoint público no backend que gera um feed XML RSS 2.0 (padrão Google Merchant Center) com todas as variantes ativas de produtos, permitindo a indexação gratuita dos produtos na aba Shopping do Google via **Scheduled Fetch**.

## Contexto Técnico
- O **Store** é um SPA (React + Vite), sem server-side rendering — não há route handlers no frontend.
- A solução é **100% backend**: endpoint Spring Boot que consulta o banco e gera o XML dinamicamente.
- O Google Merchant Center fará `GET` periódico nesse endpoint para atualizar preços e estoque.
- Produtos artesanais sem GTIN/EAN: campo `identifier_exists = FALSE` isenta o requisito de código de barras.
- Categorias usam **default ID 5144** (Religião e Espiritualidade). Sem mapeamento por categoria no MVP.

## Mapeamento de Campos — Produto → Google Shopping

| Campo Google | Origem no Sistema | Lógica |
|---|---|---|
| `g:id` | `ProductVariant.id` | UUID string |
| `g:title` | `ProductVariant.title` | Fallback para `Product.title` |
| `g:description` | `ProductVariant.description` | Strip HTML via Jsoup (`Safelist.none()`) |
| `g:link` | Construído dinamicamente | `{baseUrl}/produto/{productId}?variant={variantId}` |
| `g:image_link` | `product_media` (isMain=true) | Fallback: variant.imageUrl → product.getImageUrl() |
| `g:additional_image_link` | Outras imagens do produto | Separadas por vírgula, excluindo a capa |
| `g:condition` | Hardcoded | `"new"` |
| `g:availability` | `ProductVariant.stock` + `active` | `stock > 0 && active → "in_stock"`, senão `"out_of_stock"` |
| `g:price` | `ProductVariant.price` | Formato: `"0.00 BRL"` |
| `g:sale_price` | `ProductVariant.originalPrice` | Apenas se `originalPrice > price` |
| `g:brand` | `application.yml` config | Default: `"Ateliê Filhos de Aruanda"` |
| `g:gtin` | `ProductVariant.gtin` | Omitido se null/blank |
| `g:mpn` | `ProductVariant.sku` | SKU como MPN |
| `g:identifier_exists` | Derivado do `gtin` | `gtin != null && !blank → "TRUE"`, senão `"FALSE"` |
| `g:google_product_category` | Config YAML | Default: `"5144"` |
| `g:color` | `ProductVariant.color` | Omitido se null |
| `g:size` | `ProductVariant.size` | Omitido se null |
| `g:item_group_id` | `Product.id` | Agrupa variantes do mesmo produto |

---
# 🧹 FEATURE: Limpeza de Warnings do Build (Backend)

## Objetivo
Eliminar os warnings que aparecem no `mvn compile` do backend para que o build fique silencioso e regressões fiquem visíveis. São de dois tipos:

1. **MapStruct `Unmapped target property`** (7 ocorrências em 6 mappers) — campos do alvo sem origem declarada; geram código que deixa o campo `null` silenciosamente.
2. **javac `deprecation` / `unchecked`** (2 arquivos) — uso de API depreciada e cast cru sem checagem de tipo.

## Auditoria Realizada (2026-05-19)

| Arquivo | Categoria | Detalhe do warning | Causa provável |
|---|---|---|---|
| `infrastructure/persistence/service/mapper/ServiceProviderPersistenceMapper.java` (linha 12) | MapStruct | `Unmapped target properties: "providerId, title"` em `toDomain` | Domain tem `setTitle` como alias de `setName` e `providerId` distinto de `id`. |
| `infrastructure/persistence/marketing/mapper/EmailSignaturePersistenceMapper.java` (linha 10) | MapStruct | `Unmapped target property: "title"` (toDomain) e `"signatureId"` (toEntity) | Aliases entre domain/entity para nome e id. |
| `infrastructure/persistence/blog/mapper/BlogPersistenceMapper.java` (linha 30) | MapStruct | `Unmapped target property: "id"` (toDomain de `BlogPostProduct`) | Entity tem `linkId`; domain expõe `id` separadamente. |
| `infrastructure/persistence/marketing/mapper/AbandonedCartPersistenceMapper.java` (linhas 16,18) | MapStruct | `Unmapped target properties: "id"` (toDomain) e `"abandonedConfigId"` (toEntity) | Domain `AbandonedCartConfig.id` ↔ entity `abandonedConfigId`. |
| `infrastructure/persistence/marketing/mapper/EmailCampaignPersistenceMapper.java` (linha 12) | MapStruct | `Unmapped target property: "title"` em `toDomain` | Domain `EmailCampaign` provavelmente tem `setTitle` como alias. |
| `infrastructure/persistence/product/mapper/ProductPersistenceMapper.java` (linha 47) | MapStruct | `Unmapped target properties: "variantId, slug"` em `toDomainVariant` | Domain `ProductVariant` tem campo `slug` que entity não possui e builder expõe `variantId`. |
| `api/shipping/controller/ShippingController.java` (linha 42) | unchecked | `(List<Object>) (List<?>) quoteRequest.getItems()` | Double-cast cru sem tipo seguro. |
| `application/service/payment/PaymentService.java` | deprecation | Detalhe oculto pelo build — exige `-Xlint:deprecation` | Algum método marcado `@Deprecated` na cadeia (Stripe SDK / Spring / próprio domínio). |

## Princípios das Tarefas

⚠️ **REGRA ESTRITA: NENHUMA TAREFA DEPENDE DE OUTRA PARA SER VALIDADA.**

Cada tarefa abaixo:
- Modifica arquivos isolados em sua camada (Application, API, ou Config).
- É validada **isoladamente** com testes específicos.
- Pode ser executada por agentes diferentes em paralelo, em worktrees independentes.
- Critério de aceitação: testes passando + build sem erros + sem regressões.
- Segue o fluxo TDD: testes escritos ANTES da implementação.
- Respeita a hierarquia: testes → implementação.

---

## TAREFA GS.01 — Configuração de Infraestrutura (YAML + .env + Properties)

### Branch sugerida: `feature/google-shopping-feed-config`
### Worktree: `../feature-google-shopping-feed-config`
### Prioridade: ALTA (base para GS.02 e GS.03)

### Descrição
Adicionar a seção `google-shopping.feed` no `application.yml` e a variável `GOOGLE_SHOPPING_BASE_URL` no `.env`. Criar a classe `GoogleShoppingFeedProperties` como `@ConfigurationProperties` para ler essas configs.

### Mudanças
1. **`backend/src/main/resources/application.yml`** — Adicionar sob `app:`:
   ```yaml
   google-shopping:
     feed:
       base-url: ${GOOGLE_SHOPPING_BASE_URL:http://localhost:3000}
       brand: "Ateliê Filhos de Aruanda"
       store-name: "Ateliê Filhos de Aruanda"
       store-description: "Artigos religiosos e artesanais"
       default-category-id: "5144"
   ```
2. **`.env`** — Adicionar: `GOOGLE_SHOPPING_BASE_URL=http://localhost:3000`
3. **Criar `GoogleShoppingFeedProperties.java`** em `application/service/catalog/feed/`:
   - `@Component` + `@ConfigurationProperties(prefix = "app.google-shopping.feed")`
   - Campos: `baseUrl`, `brand`, `storeName`, `storeDescription`, `defaultCategoryId`
   - Getters/Setters (padrão Spring)

### Validação independente
```bash
cd ../feature-google-shopping-feed-config/backend && mvn compile -DskipTests
```
Aceitação: `BUILD SUCCESS` + properties injetadas corretamente.

---

## TAREFA GS.02 — Service de Geração do Feed XML (Application Layer)

### Branch sugerida: `feature/google-shopping-feed-service`
### Worktree: `../feature-google-shopping-feed-service`
### Prioridade: ALTA (core da funcionalidade)

### Descrição
Criar a interface `GoogleShoppingFeedService` e a implementação `GoogleShoppingFeedServiceImpl` que gera o XML RSS 2.0 completo para o Google Merchant Center.

### Mudanças
1. **Criar `GoogleShoppingFeedService.java`** (interface) em `application/service/catalog/feed/`:
   - Método: `String generateFeed()` — gera e retorna o XML completo do feed

2. **Criar `GoogleShoppingFeedServiceImpl.java`** em `application/service/catalog/feed/`:
   - Depende de: `ProductGateway`, `GoogleShoppingFeedProperties`
   - Usa `ProductGateway.findByActiveTrue(Pageable.unpaged())` para buscar todos os produtos ativos
   - Para cada produto ativo, itera sobre variantes ativas e mapeia para tags `<item>` conforme tabela acima
   - Usa `Jsoup.clean(description, "", Safelist.none())` para strip de HTML
   - Usa `XMLStreamWriter` (javax.xml.stream) para construir o XML de forma segura contra injection
   - Formato de preço: `String.format("%.2f BRL", price)`
   - Resolução de imagem: product_media (isMain=true) → variant.imageUrl → product.getImageUrl()
   - `sale_price` apenas quando `originalPrice != null && originalPrice.compareTo(price) > 0`
   - Cache implícito via controller (não no service)

3. **Adicionar dependência Jsoup no `pom.xml`**:
   ```xml
   <dependency>
     <groupId>org.jsoup</groupId>
     <artifactId>jsoup</artifactId>
     <version>1.17.2</version>
   </dependency>
   ```

4. **Criar `GoogleShoppingFeedServiceImplTest.java`** (TDD — testes PRIMEIRO) em `test/.../application/service/catalog/feed/`:
   - Padrão: `@ExtendWith(MockitoExtension.class)` + construtor manual (sem `@InjectMocks`)
   - Cenários obrigatórios:

   | Cenário | Tag | Descrição |
   |---|---|---|
   | `[CF01]` | Happy path | Feed com 1 produto ativo + 1 variante → XML válido |
   | `[CF02]` | Múltiplas variantes | Produto com 2 variantes → 2 `<item>` com mesmo `item_group_id` |
   | `[CF03]` | Variante sem GTIN | `gtin = null` → `identifier_exists = FALSE` |
   | `[CF04]` | Variante com GTIN | `gtin` preenchido → `identifier_exists = TRUE` |
   | `[CF05]` | Produto com desconto | `originalPrice > price` → `sale_price` presente |
   | `[CF06]` | Produto sem desconto | `originalPrice = null` → `sale_price` ausente |
   | `[FE01]` | Nenhum produto ativo | Feed com `<channel>` mas sem `<item>` |
   | `[FE02]` | Variante inativa | `active = false` → NÃO aparece no feed |
   | `[BC01]` | Descrição com HTML | `<p>Texto <b>bold</b></p>` → strip para `Texto bold` |
   | `[BC02]` | Estoque zero | `stock = 0` → `availability = out_of_stock` |
   | `[BC03]` | Estoque positivo | `stock = 5` → `availability = in_stock` |
   | `[SI01]` | XSS no título | Script no título → sanitizado no XML (caracteres escapados) |
   | `[SI02]` | XSS na descrição | Tags maliciosas → removidas pelo Jsoup |

### Validação independente
```bash
cd ../feature-google-shopping-feed-service/backend && mvn test -Dtest="GoogleShoppingFeedServiceImplTest"
```
Aceitação: ≥13 testes passando.

---

## TAREFA GS.03 — Controller do Feed XML (API Layer)

### Branch sugerida: `feature/google-shopping-feed-controller`
### Worktree: `../feature-google-shopping-feed-controller`
### Prioridade: ALTA (expõe o endpoint)

### Descrição
Criar o controller REST que expõe o endpoint público `GET /api/products/feed/google-shopping` retornando o XML com Content-Type apropriado e cache header.

### Mudanças
1. **Criar `GoogleShoppingFeedController.java`** em `api/catalog/feed/`:
   - `@RestController` + `@RequestMapping("/api/products/feed")`
   - Método: `@GetMapping(value = "/google-shopping", produces = MediaType.APPLICATION_XML_VALUE)`
   - Retorna `ResponseEntity<String>` com `Content-Type: application/xml`
   - `Cache-Control: max-age=3600` (1 hora — evita rebuild a cada request do Google)
   - Sem autenticação (já coberto por `GET /api/products/**` permitAll existente no SecurityConfig)

2. **Criar `GoogleShoppingFeedControllerDDTTest.java`** (TDD — testes PRIMEIRO) em `test/.../api/catalog/feed/`:
   - Padrão: `@WebMvcTest(GoogleShoppingFeedController.class)` + `@MockBean`
   - Cenários obrigatórios:

   | Cenário | Tag | Descrição |
   |---|---|---|
   | `[CF01]` | Happy path | GET retorna 200 + Content-Type `application/xml` |
   | `[CF02]` | XML válido | Response começa com `<?xml version="1.0"?>` e contém `<rss>` |
   | `[SA01]` | Acesso público | Request sem autenticação → 200 (não 401/403) |
   | `[BC01]` | Cache header | Response contém header `Cache-Control` |

### Validação independente
```bash
cd ../feature-google-shopping-feed-controller/backend && mvn test -Dtest="GoogleShoppingFeedControllerDDTTest"
```
Aceitação: ≥4 testes passando.

---

## TAREFA GS.04 — Correção do Bug Schema.org (Store)

### Branch sugerida: `fix/store-schema-org-product-url`
### Worktree: `../fix-store-schema-org-product-url`
### Prioridade: MÉDIA (bug existente — URL quebrada nos dados estruturados)

### Descrição
O Schema.org `ItemList` na `ShopPage.tsx` (linha 62) gera URLs com `/product/` (inglês) em vez de `/produto/` (português), quebrando a correspondência com a rota real do React Router. Também usa o domínio secundário `ateliefilhosdearuanda.com.br` em vez do principal `mundodearuanda.com.br`.

### Mudanças
1. **`store/src/pages/ShopPage.tsx` linha 62**:
   - Antes: `.../product/${product.id}` com fallback `ateliefilhosdearuanda.com.br`
   - Depois: `.../produto/${product.id}` com fallback `mundodearuanda.com.br`

### Validação independente
```bash
cd ../fix-store-schema-org-product-url/store && npm run build
```
Aceitação: build sem erros + URL correta no Schema.org.

---

## Ordem de Execução

⚠️ **NENHUMA tarefa depende de outra para ser validada** (regra estrita).

Recomendação operacional (não bloqueante):
- **GS.01 (config)** e **GS.04 (bug fix)** podem rodar em paralelo imediatamente.
- **GS.02 (service + testes)** e **GS.03 (controller + testes)** precisam das classes de config da GS.01, mas podem ser implementadas assumindo a interface — cada agente inclui a config mínima necessária em seu worktree.
- Cada agente: 1 worktree, 1 branch a partir de `dev`, validação isolada.
- Ao final, rodar `./scripts/backend.sh` no worktree para garantir sem regressões.

## Validação Final (pós-merge)
Após todas as TAREFAS GS.01-GS.04 mergeadas em `dev`:
```bash
cd backend && mvn test
curl http://localhost:8000/api/products/feed/google-shopping
```
Aceitação: todos os testes passando + XML válido retornado pelo endpoint.

## Configuração Google Merchant Center (Manual — pós-deploy)
1. Criar conta em [merchantcenter.google.com](https://merchantcenter.google.com)
2. Verificar propriedade do domínio `mundodearuanda.com.br`
3. **Produtos > Feeds > Adicionar feed** — Método: Scheduled Fetch — URL: `https://{backend-producao}/api/products/feed/google-shopping` — Frequência: Diariamente
4. **Gerenciar Programas** → Ativar **Free Listings**
5. Configurar **tabelas de frete** (Correios, transportadoras)
6. Aguardar indexação (24-48h)

---

# Bug Fix: Limpeza de Mídia Órfã — Vídeos e Outros Media Persistem Após Remoção

## Problema

Ao remover vídeos (ou qualquer mídia que não seja IMAGE) de um produto via PATCH no dashboard, a mídia permanecia em 3 locais:
1. **`product_media`** — linha de associação não era removida
2. **`media_assets`** — catálogo de storage não era limpo
3. **Disco/S3** — arquivo físico não era deletado

Apenas fotos (tipo IMAGE) eram parcialmente limpas, e mesmo assim com vazamentos na `media_assets` e no disco.

## Causas-Raiz Identificadas

| # | Causa | Arquivo | Impacto |
|---|-------|---------|---------|
| CR1 | `getImages()` filtrava apenas tipo `IMAGE`, excluindo URLs de `VIDEO` do `processedUrls` em `syncMedia` | `ProductVariantEntity.java:171` | Vídeos nunca entravam no set de URLs processadas, então `removeIf` nunca os removia |
| CR2 | `patchVariants` passava `variant.getImages()` (URLs existentes da entidade) como `images` param para `syncMedia`, fazendo merge com `domainMedia` em vez de substituir | `ProductService.java:~378` | Quando usuário envia `media: [{IMAGE only}]`, `processedUrls` ainda continha o vídeo vindo de `getImages()`, impedindo remoção |
| CR3 | `syncMedia` não agendava limpeza de storage quando URLs eram removidas via `removeIf` ou `clear` | `ProductService.java:~586` | `product_media` era limpo por `orphanRemoval` do JPA, mas `media_assets` e arquivo físico ficavam órfãos |
| CR4 | `MediaCleanupRegistrar.afterCommit` executava `repo.delete()` sem transação ativa — JPA nunca fazia flush | `MediaCleanupRegistrar.java` | Delete na `media_assets` era chamado mas nunca persistido no banco |
| CR5 | `deleteProduct` não coletava URLs nem agendava limpeza de storage | `ProductService.java:905` | Deletar produto inteiro limpava `product_media` (cascade) mas deixava `media_assets` + disco sujos |
| CR6 | `ProductVariantEntity.sku` mapeava coluna errada (`product_sku` → `sku`) | `ProductVariantEntity.java:90` | Bug pré-existente: V59 migrou a coluna mas entity ainda referenciava nome antigo |

---

## Correções Aplicadas (2026-05-19)

### CR1 — `getImages()` retorna todos os tipos de mídia
**Arquivo:** `ProductVariantEntity.java`
- Antes: `filter(m -> "IMAGE".equals(m.getType()))`
- Depois: retorna todas as URLs de mídia (IMAGE, VIDEO, etc.)

### CR2 — `patchVariants` passa `null` como `images` quando `domainMedia` existe
**Arquivo:** `ProductService.java`
- Antes: `syncMedia(variant, variant.getImages(), mainUrl, domainMedia, cidMap)`
- Depois: `syncMedia(variant, null, mainUrl, domainMedia, cidMap)`
- Quando o usuário fornece a lista `media` explicitamente, ela deve ser a única fonte de verdade — não fazer merge com o estado existente da entidade

### CR3 — `syncMedia` coleta URLs removidas e agenda cleanup
**Arquivo:** `ProductService.java`
- `removeIf` agora coleta URLs removidas em `Set<String> removedUrls`
- `clear()` (quando `processedUrls.isEmpty()`) também coleta URLs antes de limpar
- Ambos chamam `mediaCleanupRegistrar.scheduleCleanup(removedUrls)`
- Injeção de `MediaCleanupRegistrar` no construtor de `ProductService`

### CR4 — `MediaCleanupRegistrar` usa `TransactionTemplate` com `REQUIRES_NEW`
**Arquivo:** `MediaCleanupRegistrar.java`
- Antes: `afterCommit` chamava `mediaGateway.delete()` direto — sem transação, JPA não fazia flush
- Depois: `afterCommit` → `requiresNewTemplate.executeWithoutResult()` → `mediaGateway.delete()`
- `TransactionTemplate` com `Propagation.REQUIRES_NEW` garante transação independente que commita separadamente
- Sem transação ativa (caso de teste): executa imediatamente também com `REQUIRES_NEW`

### CR5 — `deleteProduct` coleta URLs antes do delete e agenda cleanup
**Arquivo:** `ProductService.java`
- Antes: `productGateway.delete(productEntity)` direto
- Depois: coleta URLs de todas as variantes e do produto, depois do delete agenda `mediaCleanupRegistrar.scheduleCleanup(allMediaUrls)`

### CR6 — `ProductVariantEntity.sku` column mapping
**Arquivo:** `ProductVariantEntity.java`
- `@Column(name = "product_sku")` → `@Column(name = "sku")`

### Outras correções
- `LocalStorageService.delete(String)` — deleta do disco E da `media_assets` (via `repo.findByStorageKey` + `repo.delete`)
- `LocalStorageService.cleanupOrphans()` — implementação do método de interface
- `S3MediaStorageService.cleanupOrphans()` — implementação do método de interface
- `MediaGateway.java` — adicionado `cleanupOrphans()` na interface
- `AdminController.java` — adicionado endpoint `POST /api/admin/media/cleanup-orphans`
- `V60__cleanup_orphan_media_assets.sql` — migration Flyway para limpar órfãos existentes na `media_assets`
- `NewsletterController.java` — removida importação não utilizada de `RequestParam` (bloqueava checkstyle)
- `ProductServiceDDTTest.java` / `ProductVariantDDTTest.java` — atualizados com `MediaCleanupRegistrar` no construtor

---

## Novos Arquivos Criados

| Arquivo | Descrição |
|---------|-----------|
| `domain/media/MediaCleanupRegistrar.java` | Componente que agenda `mediaGateway.delete()` pós-commit com transação `REQUIRES_NEW` |
| `db/migration/V60__cleanup_orphan_media_assets.sql` | Migração Flyway que deleta rows de `media_assets` cujo `storage_key` não existe em `product_media` nem `review_media` |

---

## Testes E2E Realizados (2026-05-19)

| Cenário | `product_media` | `media_assets` | Disco | Resultado |
|---------|-----------------|----------------|-------|-----------|
| Adicionar vídeo → remover via PATCH | vídeo removido | vídeo removido | .mp4 removido | **PASS** |
| Deletar produto com mídia | todas linhas removidas | linhas removidas | arquivos removidos | **PASS** |

---

## Tarefas Pendentes

### TAREFA MC.01 — Testar endpoint `POST /api/admin/media/cleanup-orphans`
**Prioridade:** ALTA
**Descrição:** Verificar que o endpoint de limpeza manual de órfãos funciona corretamente — remove rows de `media_assets` cujo `storage_key` não está referenciado em nenhuma tabela de associação, e deleta os arquivos do disco.
**Validação:** `curl -X POST http://localhost:8000/api/admin/media/cleanup-orphans` → 200 + verificar DB e disco limpos.

### TAREFA MC.02 — Testar remoção de imagem (não só vídeo) via PATCH
**Prioridade:** MÉDIA
**Descrição:** Confirmar que a remoção de imagens (tipo IMAGE) também limpa `product_media`, `media_assets` e disco — a lógica é a mesma, mas não foi testado explicitamente.
**Validação:** Adicionar 2 imagens → remover 1 via PATCH → verificar DB e disco.

### TAREFA MC.03 — Testar `DELETE /api/products/{id}` com mídia completa
**Prioridade:** ALTA
**Descrição:** Criar produto com imagem+vídeo via API multipart, depois deletar. Verificar que `product_media`, `media_assets` e disco ficam completamente limpos.
**Validação:** Criar produto → adicionar mídia → DELETE → verificar 0 rows em product_media e media_assets + 0 arquivos órfãos no disco.

### TAREFA MC.04 — Executar `mvn verify` (build completo com testes)
**Prioridade:** MÉDIA
**Descrição:** O `mvn clean package -DskipTests` passa, mas o `verify` completo (com testes unitários) não foi executado por timeout. Precisa confirmar que os testes `ProductServiceDDTTest` e `ProductVariantDDTTest` passam com o novo parâmetro `MediaCleanupRegistrar`.
**Validação:** `mvn verify` → BUILD SUCCESS.

### TAREFA MC.05 — Review do path S3 (sem teste live)
**Prioridade:** BAIXA
**Descrição:** `S3MediaStorageService.cleanupOrphans()` e `delete()` foram implementados mas não testados com credenciais S3 reais. Revisar código para garantir consistência com `LocalStorageService`.
**Validação:** Code review manual dos métodos em `S3MediaStorageService.java`.

---

## Arquivos Modificados (Resumo)

| Arquivo | Mudança |
|---------|---------|
| `ProductService.java` | `syncMedia` (cleanup scheduling), `patchVariants` (null images), `deleteProduct` (URL collection + cleanup), construtor (+MediaCleanupRegistrar) |
| `ProductVariantEntity.java` | `getImages()` (all types), `@Column(name = "sku")` |
| `LocalStorageService.java` | `delete(String)` (disk + media_assets), `cleanupOrphans()` |
| `S3MediaStorageService.java` | `cleanupOrphans()` |
| `MediaGateway.java` | Interface + `cleanupOrphans()` |
| `AdminController.java` | `POST /api/admin/media/cleanup-orphans` |
| `MediaCleanupRegistrar.java` | Novo — agendamento pós-commit com `REQUIRES_NEW` |
| `V60__cleanup_orphan_media_assets.sql` | Novo — limpeza de órfãos existentes |
| `NewsletterController.java` | Removida importação não utilizada |
| `ProductServiceDDTTest.java` | +`MediaCleanupRegistrar` mock e construtor |
| `ProductVariantDDTTest.java` | +`MediaCleanupRegistrar` mock e construtor |

---
- Modifica **um único arquivo `.java`** (mapper, controller ou service). Pode ler outros para entender o contrato, mas só **escreve** em um.
- É validada **isoladamente** com `mvn -q compile -DskipTests 2>&1 | grep -E "<NomeDoArquivo>"` no diretório `backend/`. Saída vazia para o arquivo alvo = ok.
- Pode ser executada por agentes diferentes em paralelo, em worktrees independentes.
- Não pode introduzir mocks fakes, suprimir warning com `@SuppressWarnings` sem justificativa em comentário, nem mudar o contrato público (assinatura de método). Quando o ajuste exigir alterar o domain/entity, fazer só o necessário no arquivo do mapper via `@Mapping(... ignore = true)` ou `@Mapping(source = "x", target = "y")`.
- Critério de aceitação: build continua passando + warning específico daquele arquivo desaparece + nenhum novo warning surge.

---

## TAREFA W.01 - Eliminar warnings de `ServiceProviderPersistenceMapper`

### Branch sugerida: `chore/mapper-warning-service-provider`
### Worktree: `../chore-mapper-warning-service-provider`
### Prioridade: BAIXA

### Descrição
`MapStruct` reclama de `providerId` e `title` sem mapeamento em `toDomain(ServiceProviderEntity)`.

### Mudanças
1. Em `ServiceProviderPersistenceMapper.toDomain`, adicionar `@Mapping(target = "providerId", source = "id")` (a entity usa `providerId` como id real — confirmar lendo `ServiceProviderEntity`).
2. Para `title`: como `ServiceProvider.setTitle` é só um alias de `setName` (linha 36 do domain), marcar `@Mapping(target = "title", ignore = true)` com comentário explicando que é alias derivado de `name`.
3. Não tocar em `toEntity` se ele não estiver com warning.

### Validação independente
```bash
cd ../chore-mapper-warning-service-provider/backend
mvn -q compile -DskipTests 2>&1 | grep ServiceProviderPersistenceMapper
```
Aceitação: saída vazia para esse arquivo + `BUILD SUCCESS` no build completo.

---

## TAREFA W.02 - Eliminar warnings de `EmailSignaturePersistenceMapper`

### Branch sugerida: `chore/mapper-warning-email-signature`
### Worktree: `../chore-mapper-warning-email-signature`
### Prioridade: BAIXA

### Descrição
Warnings: `title` (toDomain, linha 10) e `signatureId` (toEntity, linha 12).

### Mudanças
1. Inspecionar `EmailSignature` (domain) e `EmailSignatureEntity` (entity) para entender os nomes reais.
2. Se `signatureId` é o `id` da entity, adicionar `@Mapping(source = "id", target = "signatureId")` no `toEntity` (ou inverso). Se `title` é alias de `name` no domain, marcar `ignore = true` com comentário.
3. Documentar no mapper a razão de cada `ignore`.

### Validação independente
```bash
cd ../chore-mapper-warning-email-signature/backend
mvn -q compile -DskipTests 2>&1 | grep EmailSignaturePersistenceMapper
```
Aceitação: saída vazia para esse arquivo.

---

## TAREFA W.03 - Eliminar warning de `BlogPersistenceMapper` (BlogPostProduct)

### Branch sugerida: `chore/mapper-warning-blog`
### Worktree: `../chore-mapper-warning-blog`
### Prioridade: BAIXA

### Descrição
Linha 30: `Unmapped target property: "id"` no `BlogPostProduct toDomain(BlogPostProductEntity)`. O entity já usa `linkId` (ignorado no `toEntity`), mas o domain expõe `id`.

### Mudanças
1. Confirmar se `BlogPostProduct.id` deve vir de `BlogPostProductEntity.linkId` ou do FK do produto.
2. Adicionar `@Mapping(source = "linkId", target = "id")` (ou o que for correto após leitura das classes).
3. Se for genuinamente sem origem, marcar `ignore = true` com comentário.

### Validação independente
```bash
cd ../chore-mapper-warning-blog/backend
mvn -q compile -DskipTests 2>&1 | grep BlogPersistenceMapper
```
Aceitação: saída vazia para esse arquivo.

---

## TAREFA W.04 - Eliminar warnings de `AbandonedCartPersistenceMapper`

### Branch sugerida: `chore/mapper-warning-abandoned-cart`
### Worktree: `../chore-mapper-warning-abandoned-cart`
### Prioridade: BAIXA

### Descrição
Linhas 16 (`id` em toDomain) e 18 (`abandonedConfigId` em toEntity). Aparentemente o id se chama `abandonedConfigId` na entity.

### Mudanças
1. Adicionar `@Mapping(source = "abandonedConfigId", target = "id")` no `toDomain`.
2. Adicionar `@Mapping(source = "id", target = "abandonedConfigId")` no `toEntity`.

### Validação independente
```bash
cd ../chore-mapper-warning-abandoned-cart/backend
mvn -q compile -DskipTests 2>&1 | grep AbandonedCartPersistenceMapper
```
Aceitação: saída vazia para esse arquivo.

---

## TAREFA W.05 - Eliminar warning de `EmailCampaignPersistenceMapper`

### Branch sugerida: `chore/mapper-warning-email-campaign`
### Worktree: `../chore-mapper-warning-email-campaign`
### Prioridade: BAIXA

### Descrição
Linha 12: `Unmapped target property: "title"` no `toDomain`. O mapper já mapeia `entityId ↔ id`. Domain provavelmente tem `setTitle` como alias.

### Mudanças
1. Confirmar a relação entre `name`/`title`/`subject` em `EmailCampaign`.
2. Se for alias, marcar `@Mapping(target = "title", ignore = true)` com comentário.
3. Se for um campo real e o entity tem coluna correspondente, mapear corretamente.

### Validação independente
```bash
cd ../chore-mapper-warning-email-campaign/backend
mvn -q compile -DskipTests 2>&1 | grep EmailCampaignPersistenceMapper
```
Aceitação: saída vazia para esse arquivo.

---

## TAREFA W.06 - Eliminar warnings de `ProductPersistenceMapper` (variant)

### Branch sugerida: `chore/mapper-warning-product-variant`
### Worktree: `../chore-mapper-warning-product-variant`
### Prioridade: BAIXA

### Descrição
Linha 47: `Unmapped target properties: "variantId, slug"` em `toDomainVariant`. O `ProductVariant` domain tem campo `slug` (linha 14 de `ProductVariant.java`) que `ProductVariantEntity` não tem como coluna física hoje. O `variantId` é um alias de builder.

### Mudanças
1. Confirmar se `slug` da variant é derivado/transient (provavelmente sim — a entity descontinuou a coluna).
2. Adicionar `@Mapping(target = "slug", ignore = true)` e `@Mapping(target = "variantId", ignore = true)` em `toDomainVariant` com comentários explicando que `slug` é transient e `variantId` é alias do `id`.

### Validação independente
```bash
cd ../chore-mapper-warning-product-variant/backend
mvn -q compile -DskipTests 2>&1 | grep ProductPersistenceMapper
```
Aceitação: saída vazia para esse arquivo.

---

## TAREFA W.07 - Eliminar `unchecked` em `ShippingController`

### Branch sugerida: `chore/shipping-controller-unchecked`
### Worktree: `../chore-shipping-controller-unchecked`
### Prioridade: MÉDIA (cast cru é code smell real)

### Descrição
`backend/.../api/shipping/controller/ShippingController.java:42`:
```java
quoteRequest.getItems() != null ? (List<Object>) (List<?>) quoteRequest.getItems() : null);
```
O double-cast esconde uma incompatibilidade de tipos entre `QuoteRequest.getItems()` e o que o `quoteService` espera.

### Mudanças
1. Ler a assinatura do método-alvo do `quoteService` para descobrir o tipo esperado (ex.: `List<ShippingItem>`).
2. Substituir o cast pela transformação correta — `.stream().map(...).collect(toList())` se for DTO→domain, ou ajustar o tipo de retorno de `QuoteRequest.getItems()` se for retipagem simples.
3. Não suprimir o warning com `@SuppressWarnings("unchecked")` — resolver a causa.

### Validação independente
```bash
cd ../chore-shipping-controller-unchecked/backend
mvn -q compile -DskipTests 2>&1 | grep ShippingController
```
Aceitação: saída vazia. Subir backend (`mvn spring-boot:run` ou `docker compose up backend`) e executar pelo menos uma cotação real via Postman/curl para garantir que o endpoint não regrediu.

---

## TAREFA W.08 - Eliminar `deprecation` em `PaymentService`

### Branch sugerida: `chore/payment-service-deprecation`
### Worktree: `../chore-payment-service-deprecation`
### Prioridade: MÉDIA

### Descrição
O build apenas reporta:
```
PaymentService.java: Some input files use or override a deprecated API.
```
Sem detalhe explícito porque o `maven-compiler-plugin` não está configurado com `-Xlint:deprecation`.

### Mudanças
1. Localizar a chamada depreciada com `javac -Xlint:deprecation` rodando direto no arquivo, ou adicionar **temporariamente** `<compilerArgs><arg>-Xlint:deprecation</arg></compilerArgs>` no `maven-compiler-plugin` do `pom.xml` para rodar `mvn compile` e ler o detalhe, depois **reverter o pom**.
2. Substituir pela API recomendada (ver Javadoc do método/classe depreciada).
3. Se for de SDK externo (ex.: Stripe), atualizar para a API equivalente da mesma major version, não fazer upgrade de versão na mesma PR.

### Validação independente
```bash
cd ../chore-payment-service-deprecation/backend
mvn -q compile -DskipTests 2>&1 | grep PaymentService
```
Aceitação: saída vazia + `pom.xml` sem alterações persistentes vindas dessa task.

---

## TAREFA W.09 - (Pós-merge / integradora) Forçar build estrito de mappers

### Branch sugerida: `chore/mappers-strict-policy`
### Prioridade: BAIXA — **executar somente após W.01-W.06 mergeadas**.

### Descrição
Adicionar `@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)` em todos os mappers MapStruct (ou via configuração global em `META-INF/services` / `MapperConfig`). Isso transforma futuros mappings ausentes em erro de compilação — não dá mais para esquecer.

### Validação independente
```bash
mvn -q compile -DskipTests
```
Aceitação: `BUILD SUCCESS` (só passa se W.01-W.06 estiverem mergeadas; caso contrário, falha — isso é intencional). **Esta tarefa viola a regra de "não depender de outra" e por isso fica explicitamente marcada como pós-merge. Não atribuir a um agente em paralelo.**

---

## Ordem de Execução das Tarefas de Warning

⚠️ **W.01-W.08 não dependem entre si** (regra estrita).

- W.01-W.06 (mappers MapStruct): paralelizáveis, cada agente em sua worktree.
- W.07 (ShippingController) e W.08 (PaymentService): paralelizáveis com as anteriores; W.07 exige smoke test do endpoint após mudança.
- W.09 (policy estrita): **NÃO** paralelizar — só rodar depois que todas as outras forem mergeadas em `main`.

## Validação Final (opcional, integradora)
Após W.01-W.08 mergeadas:
```bash
cd backend && mvn -q compile -DskipTests 2>&1 | grep -E "WARNING|warning:" | wc -l
```
Aceitação: número ≤ ao número atual de warnings **não relacionados a estas tasks**. Idealmente, zero warnings dos arquivos auditados.

---

# 🔐 FEATURE: Correções do Fluxo Google Login (Store) ✅ CONCLUÍDA (2026-05-21)

## Status final
- ✅ GL.01 mergeada em `dev` (commit de merge: `Merge fix/google-login-cart-migrate-inconsistent-state`)
- ✅ GL.02 mergeada em `dev` (commit de merge: `Merge fix/gl02-gsi-error-feedback`)
- ✅ GL.03 mergeada em `dev` (commit `17f8068bf - fix(auth): remove SPA anti-pattern + add specific error messages in AuthModal`)
- ✅ GL.04 mergeada em `dev` (commit de merge: `Merge chore/google-auth-cleanup-dead-code`)
- ✅ **GL.05** mergeada em `dev` (commit `3d3c60f11`) — fix regressão: removido `<GoogleLogin>` sr-only que causava 403 em `gsi/button`; GSI inicializado programaticamente com `use_fedcm_for_prompt: false` (independe de FedCM browser-side).

Validação pós-merge: 40 testes Jest (`authService` + `GoogleLoginButton` + `AuthModal` + `parseGoogleAuthError`) + `AuthServiceDDTTest` (33 testes backend) — todos passando + BUILD SUCCESS.

## TAREFA GL.05 — Drop iframe sr-only + GSI programático ✅

### Branch: `fix/gl05-gsi-programmatic` (mergeada e deletada)
### Worktree: `../fix-gl05-gsi-programmatic` (removido)
### Prioridade: ALTA (🔴 fix de regressão — três erros 403 no console + falha completa quando FedCM disabled)

### Contexto
Após `4830880ff fix: resolve Google login COOP error with sr-only GoogleLogin + FedCM`, o `<GoogleLogin>` em sr-only continuou montando o iframe oficial `accounts.google.com/gsi/button`. Esse endpoint impõe checagem de origin estrita (mais estrita que o popup OAuth implícito anterior), produzindo `403 origin not allowed` em todo mount. Além disso, o click handler passou a chamar `google.accounts.id.prompt()` que por padrão exige FedCM — bloqueado nativamente pelo Chrome após 3 dismissals ou via `chrome://settings/content/federatedIdentityApi`.

### Mudanças
- `store/src/components/GoogleLoginButton.tsx`:
  - Removida importação de `GoogleLogin`.
  - `useEffect` espera o script GSI carregar (poll 100ms até 5s) e chama `google.accounts.id.initialize({ client_id, callback, use_fedcm_for_prompt: false })`.
  - `handleClick` chama `google.accounts.id.prompt()` direto; cai no fallback `onError` da GL.02 se o SDK não estiver presente.
  - Renderiza apenas o `<Button>` custom; nenhum iframe Google é renderizado.
- `store/src/components/GoogleLoginButton.test.tsx` reescrito sem mock de `@react-oauth/google`:
  - 4 testes de render preservados
  - `[CF]` initialize com `use_fedcm_for_prompt: false`
  - `[CF]` callback forward com credential
  - `[FE]` callback ignorado quando sem credential
  - `prompt` chamado no click, não chamado quando disabled
  - `[FE]` `onError` quando `window.google` ausente


## Objetivo
Resolver 4 problemas identificados na auditoria do fluxo `Google Login` da Store (POST `/api/auth/sessions/google` + `GoogleLoginButton` + `AuthModal`): 1 bug funcional grave, 2 melhorias de UX, 1 limpeza de dead code no backend.

## Auditoria Realizada (2026-05-21)

| # | Severidade | Local | Tipo |
|---|---|---|---|
| GL.01 | 🔴 Bug funcional | `store/src/services/authService.ts:79-99` | Falha em `cartService.migrate` re-throw deixa o usuário logado em localStorage mas vê toast "falha" — estado inconsistente |
| GL.02 | 🟡 UX + code smell | `store/src/components/GoogleLoginButton.tsx` | Clique sem feedback quando GSI SDK não carregou; acoplamento implícito entre Button custom e `<GoogleLogin>` oculto via singleton GSI |
| GL.03 | 🟡 UX + anti-padrão | `store/src/components/AuthModal.tsx` | `window.location.reload()` pós-login (anti-padrão SPA) + mensagem de erro genérica sem distinguir 401/403/422/500/ERR_NETWORK |
| GL.04 | 🟢 Limpeza backend | `backend/.../GoogleAuthUrlResponse.java` + `backend/.../AuthService.java:271` | DTO `GoogleAuthUrlResponse` órfão (Javadoc declara endpoint que não existe); password prefix `"GOOGLE_OAUTH_"` hardcoded sem comentário |

## Princípios das Tarefas

⚠️ **REGRA ESTRITA: NENHUMA TAREFA DEPENDE DE OUTRA PARA SER VALIDADA.**

Cada tarefa abaixo:
- Modifica **arquivos isolados** entre tarefas (sem sobreposição — confirmado abaixo).
- É validada **isoladamente** com testes Jest específicos (frontend) ou `mvn test` (backend).
- Pode ser executada por agentes diferentes em paralelo, em worktrees independentes a partir de `dev`.
- Critério de aceitação: testes novos passando + testes existentes preservados + zero regressões.
- Segue padrão DDT/teste de regressão: adicionar teste que falha sem o fix.

**Matriz de arquivos por tarefa (sem sobreposição):**

| Tarefa | Arquivos modificados |
|---|---|
| GL.01 | `store/src/services/authService.ts`, `store/src/services/authService.test.ts` |
| GL.02 | `store/src/components/GoogleLoginButton.tsx`, `store/src/components/GoogleLoginButton.test.tsx` |
| GL.03 | `store/src/components/AuthModal.tsx`, `store/src/components/AuthModal.test.tsx`, **novo** `store/src/services/parseGoogleAuthError.ts`, **novo** `store/src/services/parseGoogleAuthError.test.ts` |
| GL.04 | **deletar** `backend/.../GoogleAuthUrlResponse.java`, `backend/.../AuthService.java` (1 linha + comentário) |

---

## TAREFA GL.01 — Fix inconsistência de estado quando `cartService.migrate` falha ✅

### Branch sugerida: `fix/google-login-cart-migrate-inconsistent-state` (mergeada e deletada)
### Worktree: `../fix-google-login-cart-migrate` (removido)
### Prioridade: ALTA (🔴 bug funcional grave)
### Resultado: bug pattern aplicado também em `login()` (email/senha) — mesma classe de bug, escopo expandido. 12 testes Jest passando.

### Contexto do bug
`authService.googleLoginWithIdToken` chama `setSession(response.data)` ANTES de `await cartService.migrate(...)`. Se a migrate falha (rede, conflito de carrinho, 5xx no backend), a exceção é re-thrown pelo catch externo. Mas `setSession` JÁ gravou `localStorage.user` e `currentUser` em memória. O `AuthModal.handleGoogleSuccess` então mostra `"Falha ao entrar com Google. Tente novamente"` — porém o usuário está logado de fato. Recarregar a página confirma o login mas a UX é confusa.

### Mudanças
1. Em `store/src/services/authService.ts:79-99`, envolver `cartService.migrate(...)` em try/catch interno:
   ```ts
   if (response.data) {
     authService.setSession(response.data);
     try {
       await cartService.migrate(response.data.id);
     } catch (migrateError) {
       // Falha de migração de carrinho NÃO deve invalidar o login. O usuário
       // já está autenticado (setSession executou). Logamos para telemetria
       // e seguimos retornando o user.
       console.warn('[authService] Cart migration failed after Google login:', migrateError);
     }
     window.dispatchEvent(new Event('auth-changed'));
     return response.data;
   }
   ```
2. Em `store/src/services/authService.test.ts`, adicionar 2 cenários:
   - **[CF] `should complete Google login even when cart migration fails`** — mock `cartService.migrate` para lançar erro, assertar que `googleLoginWithIdToken` retorna o user (não rejeita) e que `localStorage.user` está populado.
   - **[CF] `should call setSession before cart migration`** — verifica ordem (setSession antes de migrate) para garantir que o estado é gravado independente do resultado da migrate.

### Validação independente
```bash
cd ../fix-google-login-cart-migrate/store
npx jest src/services/authService.test.ts
```
Aceitação: testes existentes continuam passando + 2 testes novos passando + ao reverter o try/catch interno, os 2 novos testes falham (verificação de regressão).

---

## TAREFA GL.02 — Fix feedback de erro quando GSI SDK não disponível ✅

### Branch usada: `fix/gl02-gsi-error-feedback` (sufixo divergente do sugerido — mergeada e deletada)
### Worktree: `../gl02-fix-gsi-error-feedback` (removido)
### Prioridade: MÉDIA (🟡 UX bug)
### Resultado: 9 testes Jest passando (incluindo regressão `should call onError when GSI SDK is not loaded`).

### Contexto do bug
`GoogleLoginButton.tsx:18-25` define `handleGooglePrompt()` que retorna silenciosamente se `window.google.accounts.id.prompt` é `undefined`. Cenários onde isso acontece:
- Rede lenta — script `accounts.google.com/gsi/client` ainda não carregou
- Bloqueador de tracker bloqueou o script (uBlock Origin, Brave Shield agressivo)
- Erro de inicialização do `GoogleOAuthProvider` (env `VITE_GOOGLE_CLIENT_ID` vazio)

Em todos os casos, o usuário clica e **nada acontece** — sem toast, sem indicação de problema, sem callback.

### Mudanças
1. Em `store/src/components/GoogleLoginButton.tsx:18-25`, transformar `handleGooglePrompt` para receber o `onError` callback e chamar quando GSI não estiver disponível:
   ```ts
   const handleClick = useCallback(() => {
     const gsiPrompt = (window as unknown as {
       google?: { accounts?: { id?: { prompt?: (cb?: unknown) => void } } };
     }).google?.accounts?.id?.prompt;
     if (!gsiPrompt) {
       onError(new Error('Google Sign-In indisponível. Recarregue a página ou desative bloqueadores de script.'));
       return;
     }
     gsiPrompt(undefined);
   }, [onError]);
   ```
2. Em `store/src/components/GoogleLoginButton.test.tsx`, adicionar 2 cenários:
   - **[FE] `should call onError when GSI SDK is not loaded`** — assegurar que `window.google` é `undefined`, click no botão, verify `onError` foi chamado com mensagem amigável.
   - **[CF] `should call gsiPrompt when SDK is available`** — mock `window.google.accounts.id.prompt`, click, verify foi chamado.

### Validação independente
```bash
cd ../fix-google-login-button-gsi-fallback/store
npx jest src/components/GoogleLoginButton.test.tsx
```
Aceitação: testes existentes preservados + 2 novos passando + ao reverter o `if (!gsiPrompt)` guard, o teste `should call onError when GSI SDK is not loaded` falha.

---

## TAREFA GL.03 — Fix anti-padrão SPA + mensagens de erro específicas no AuthModal ✅

### Branch: já integrada em `dev` via commit direto `17f8068bf` (sem worktree separada — implementação prévia já merged)
### Prioridade: MÉDIA (🟡 UX + anti-padrão)
### Resultado: `parseGoogleAuthError` + testes (12 cenários) + `AuthModal.test.tsx` (6 cenários) — 18 testes passando. `window.location.reload()` removido do `handleGoogleSuccess`.

### Contexto do bug
- `AuthModal.tsx:41` faz `window.location.reload()` após login Google bem-sucedido — anti-padrão SPA. O `setSession` + dispatch de `auth-changed` já é suficiente para sincronizar UIContext/FavoritesContext.
- `AuthModal.tsx:44` mostra mensagem genérica para qualquer erro: `"Falha ao entrar com Google. Tente novamente"`. Não distingue:
  - `401` (token inválido/expirado pelo Google)
  - `403` (role incompatível — ADMIN tentando logar via store)
  - `422` (email não verificado pelo Google)
  - `500` (config errada do backend — client_id inválido)
  - `ERR_NETWORK` (backend offline)

### Mudanças

#### 1. Criar utility de parse de erro: `store/src/services/parseGoogleAuthError.ts`
```ts
import type { AxiosError } from 'axios';

/**
 * Mapeia erros do fluxo Google Login para mensagens amigáveis específicas
 * por status HTTP. Espelha o padrão usado em `dashboard/.../AuthService.ts`.
 *
 * @param error Erro capturado do try/catch (Axios, Error genérico ou unknown).
 * @returns Mensagem em pt-BR pronta para exibir em toast/alerta.
 */
export function parseGoogleAuthError(error: unknown): string {
  const axiosErr = error as AxiosError<{ message?: string; detail?: string }>;
  const status = axiosErr?.response?.status;
  const backendMsg = axiosErr?.response?.data?.message ?? axiosErr?.response?.data?.detail;

  if (axiosErr?.code === 'ERR_NETWORK') {
    return 'Não foi possível conectar ao servidor. Verifique sua conexão.';
  }
  if (status === 401) return 'Credencial do Google inválida ou expirada. Tente novamente.';
  if (status === 403) return 'Esta conta Google não tem permissão para acessar a loja.';
  if (status === 422) return backendMsg || 'Conta Google sem email verificado.';
  if (status && status >= 500) return 'Erro interno no servidor. Tente novamente em instantes.';
  return backendMsg || 'Falha ao entrar com Google. Tente novamente.';
}
```

#### 2. Criar testes da utility: `store/src/services/parseGoogleAuthError.test.ts`
- Mínimo 6 cenários: ERR_NETWORK, 401, 403, 422 com msg backend, 500, fallback genérico (sem status). Cada teste verifica a mensagem retornada.

#### 3. Em `store/src/components/AuthModal.tsx`:
- Remover `window.location.reload()` da linha 41 (o `auth-changed` event já existe).
- Importar e usar `parseGoogleAuthError` em `handleGoogleSuccess` catch:
  ```ts
  catch (error) {
    console.error("[Google Login] Erro:", error);
    addToast(parseGoogleAuthError(error), "error");
  }
  ```
- Mesma substituição em `handleGoogleError` se aplicável.

#### 4. Em `store/src/components/AuthModal.test.tsx`:
- Adicionar 2 cenários:
  - **[CF] `should show 403 message when backend rejects role`** — mock `googleLoginWithIdToken` lançando erro com `response.status = 403`, click no botão, verify toast contém "permissão".
  - **[CF] `should NOT call window.location.reload after successful login`** — spy em `window.location.reload`, simular sucesso, assertar `not.toHaveBeenCalled()`.

### Validação independente
```bash
cd ../fix-auth-modal-google-error-parsing/store
npx jest src/services/parseGoogleAuthError.test.ts src/components/AuthModal.test.tsx
```
Aceitação: 6+ testes novos em parseGoogleAuthError + 2 novos em AuthModal + testes existentes preservados.

---

## TAREFA GL.04 — Limpeza backend: deletar `GoogleAuthUrlResponse` + documentar password prefix ✅

### Branch sugerida: `chore/google-auth-cleanup-dead-code` (mergeada e deletada)
### Worktree: `../chore-google-auth-cleanup` (removido)
### Prioridade: BAIXA (🟢 limpeza)
### Resultado: DTO órfão removido, comentário do prefixo `GOOGLE_OAUTH_` adicionado. `AuthServiceDDTTest` (33 testes) + `mvn compile` BUILD SUCCESS.

### Contexto
- **Dead code:** `GoogleAuthUrlResponse.java` é uma DTO sem nenhum caller no projeto. O Javadoc afirma que ela é "Contrato de saída do endpoint: GET /auth/google/url" — esse endpoint **não existe** no `AuthController` nem em qualquer outro controller. Sugere implementação incompleta de fluxo server-side OAuth redirect que foi abandonada. Manter o arquivo confunde futuros leitores.
- **Documentação ausente:** Em `AuthService.googleLogin` (linha ~271), usuários criados via Google recebem `password = "GOOGLE_OAUTH_" + UUID.randomUUID()` (hash via BCrypt). Esse prefixo não é usado em lugar nenhum para detectar contas Google (o sinal correto é `googleId != null`). Adicionar comentário explicando que é apenas placeholder para `@NotNull`.

### Mudanças

#### 1. Deletar dead code
- Remover `backend/src/main/java/com/atelie/ecommerce/application/dto/auth/GoogleAuthUrlResponse.java`.
- Confirmar com `grep -r "GoogleAuthUrlResponse" backend/src` → saída vazia antes de mergear.

#### 2. Comentar prefixo de senha em `AuthService.java`
- Localizar a linha (próximo a 271):
  ```java
  .password(passwordEncoder.encode("GOOGLE_OAUTH_" + UUID.randomUUID()))
  ```
- Adicionar comentário imediatamente acima:
  ```java
  // Placeholder para satisfazer @NotNull password no schema. Usuários
  // criados via OAuth nunca usam essa senha — o sinal canônico de
  // "conta Google" é `googleId != null`, não o prefixo. Não use o prefixo
  // para detecção de origem.
  ```

### Validação independente
```bash
cd ../chore-google-auth-cleanup/backend
mvn compile -DskipTests
grep -r "GoogleAuthUrlResponse" src/main/java src/test/java
mvn test -Dtest='AuthServiceDDTTest'
```
Aceitação:
- `BUILD SUCCESS` no compile
- `grep` retorna 0 ocorrências (dead code removido)
- `AuthServiceDDTTest` continua passando (zero regressão funcional — só limpeza)

---

## Ordem de Execução das Tarefas Google Login

⚠️ **GL.01-GL.04 não dependem entre si** (regra estrita).

Recomendação operacional (não bloqueante):
- **GL.01 (bug grave)** e **GL.02 (UX)**: paralelizáveis imediatamente, atacam arquivos completamente diferentes.
- **GL.03**: paralelizável com GL.01 e GL.02 (toca AuthModal + cria 2 arquivos novos — nenhuma sobreposição).
- **GL.04 (limpeza backend)**: paralelizável com tudo (toca apenas backend Java).
- Cada agente: 1 worktree a partir de `dev`, 1 branch, validação isolada via Jest (GL.01-03) ou Maven (GL.04).

## Validação Final (opcional, integradora)
Após todas as TAREFAS GL.01-GL.04 mergeadas em `dev`:
```bash
# Frontend
cd store && npx jest src/services/authService src/components/GoogleLoginButton src/components/AuthModal src/services/parseGoogleAuthError

# Backend
cd ../backend && mvn test -Dtest='AuthServiceDDTTest,GoogleAuthServiceDDTTest'

# Smoke test E2E (manual no browser)
# 1. Anônimo → clicar "Continuar com Google" → fluxo FedCM dispara
# 2. Forçar erro (ex: 403) → toast mostra mensagem específica, não genérica
# 3. Sucesso → modal fecha SEM reload, navegação SPA fluida
# 4. Bloqueador de tracker ativo → toast "Google Sign-In indisponível..."
```
Aceitação:
- Todos os testes Jest passando
- Testes do backend `AuthServiceDDTTest` + `GoogleAuthServiceDDTTest` passando
- Smoke test E2E manual com 4 cenários passando
- `grep -r "GoogleAuthUrlResponse" backend/src` retorna vazio
- `grep "window.location.reload" store/src/components/AuthModal.tsx` retorna vazio
