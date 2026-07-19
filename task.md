# [x] Tasks — Correção do Frete (Checkout)

## Metodologia
- Workflow: BD → tests backend → backend → tests frontend → frontend (fonte da verdade)
- Nunca modificar testes
- Nunca modificar backend sem autorização explícita

---

## HIGH PRIORITY

### BUG#1 — CartDrawer → CheckoutPage: estado `cep` perdido na navegação

**Problema:**
`CartDrawer.tsx:309` navega com `{ shippingSelected, cepCode }`.
`CheckoutPage.tsx:74` destrutura `{ shippingSelected, cep }`.
`cep` é sempre `undefined` quando o usuário vem do CartDrawer.

**Impacto:**
Visitantes (sem endereço salvo) vindos do CartDrawer não têm o cálculo automático de frete ao carregar o Checkout. A linha `if (cep) handleCalculateShipping(cep)` em `initCheckout` (line 288) nunca executa. Usuário precisa digitar o CEP manualmente para ver opções de frete.

**Arquivos:**
- `store/src/components/CartDrawer.tsx:309`
- `store/src/pages/CheckoutPage.tsx:74`

**Correção sugerida:**
Renomear `cepCode` para `cep` no `navigate()` do CartDrawer (linha 309), OU renomear a desestruturação no CheckoutPage para `cepCode`.

---

### BUG#2 — MelhorEnvioDriver perde campo `id` na filtragem de opções

**Problema:**
`MelhorEnvioDriver.java:337-367`: o `.map()` cria um novo `HashMap<String, Object>` para cada opção, mas **não copia o campo `id`** da resposta da API do Melhor Envio. Só copia: `name`, `price`, `original_price`, `delivery_time`, `free_shipping`.

**Impacto:**
`ShippingService.java:90-92` usa `shippingOption.get("id")` que retorna `null`, caindo no fallback para `shippingOption.get("name")`. O `id` do `ShippingOptionVO` vira o nome da transportadora (ex: "Correios PAC") em vez do ID numérico da API (ex: "1").

**Arquivos:**
- `backend/.../infrastructure/service/shipping/MelhorEnvioDriver.java:337-367`

**Correção sugerida:**
Adicionar `option.put("id", apiResponse.get("id"))` no mapa de opção filtrada (antes de `return option` na linha 366).

---

### BUG#3 — OrderService fallback silencioso aceita frete do frontend sem validação

**Problema:**
`OrderService.java:215-218`: se o recálculo de frete lançar exceção, o `catch` atribui `recalculatedShippingCost = request.shippingCost()` — o valor enviado pelo frontend — **sem nenhuma validação ou comparação**.

**Impacto:**
Quebra o princípio Zero Trust. Um frontend comprometido (ou interceptação de rede) pode enviar qualquer valor de frete sem o servidor verificar.

**Arquivos:**
- `backend/.../application/service/order/OrderService.java:215-218`

**Correção sugerida:**
Em vez de aceitar o valor do frontend, logar o erro e lançar exceção (impedindo o pedido), ou aplicar validação de sanity check (ex: tolerância de ±5% vs. último cálculo conhecido).

---

### BUG#4 — MelhorEnvioGatewayAdapter faz `Integer.parseInt` em `serviceId` não numérico

**Problema:**
`MelhorEnvioGatewayAdapter.java:85`: `Integer.parseInt(order.getShippingServiceId())` — como o `serviceId` pode ser "Correios PAC" (vindo do chain BUG#2 → BUG#3), lança `NumberFormatException`.

**Impacto:**
A automação pós-pagamento (geração de etiqueta no Melhor Envio) quebra silenciosamente. O pedido é criado, o pagamento é aprovado, mas a etiqueta de envio nunca é gerada. Administrador precisa intervir manualmente.

**Arquivos:**
- `backend/.../infrastructure/shipping/melhorenvio/adapter/MelhorEnvioGatewayAdapter.java:85`

**Correção sugerida:**
Validar que `shippingServiceId` é numérico antes do `parseInt`, e tratar erro com mensagem clara. Idealmente, o ID numérico correto já deveria estar gravado no pedido após correção do BUG#2 e BUG#5.

---

## MEDIUM PRIORITY

### BUG#5 — `shippingServiceId` e `shippingServiceName` não são recalculados no servidor

**Problema:**
`OrderService.java:138`: `shippingServiceId` e `shippingServiceName` são setados diretamente do request do frontend, sem validação no recálculo.
O recálculo (linhas 198-221) só corrige `shippingCost`. Se o frontend enviar um `serviceId` inválido ou divergente, o servidor:
1. Não acha matching no recálculo (linha 211)
2. Cai no fallback `quoteResponse.shippingCost()` (linha 213) — valor do mais barato
3. Mas mantém o `serviceId` inválido vindo do frontend

**Impacto:**
Inconsistência entre custo e serviço de frete no pedido. O custo pode ser de uma transportadora diferente do `serviceId` gravado.

**Arquivos:**
- `backend/.../application/service/order/OrderService.java:138, 198-221`

**Correção sugerida:**
Após o recálculo, atualizar `shippingServiceId` e `shippingServiceName` a partir da opção encontrada no matching (ou da primeira opção/shippingCost no fallback).

---

### BUG#6 — `handleCalculateShipping` usa campo instável `provider` (name) para persistir seleção

**Problema:**
`CheckoutPage.tsx:184`: `const stillAvailable = displayOptions.find(order => order.provider === prevShipping.provider)` — usa o campo `provider` que é mapeado de `shippingOption.name` (nome da transportadora). Se o nome mudar entre cotações (ex: "PAC" vs "Correios PAC"), a seleção é perdida.

**Impacto:**
Usuário perde a opção de frete selecionada ao recalcular com CEP diferente. UX degradada.

**Arquivos:**
- `store/src/pages/CheckoutPage.tsx:184`

**Correção sugerida:**
Usar `id` em vez de `provider` para matching: `order.id === prevShipping.id`.

---

## BAIXA PRIORITY

### BUG#7 — Erro de carregamento de endereços é engolido silenciosamente

**Problema:**
`CheckoutPage.tsx:283-284`: `catch (addrLoadError) { console.error(addrLoadError) }` — o erro ao carregar endereços salvos não é exibido ao usuário.

**Impacto:**
Usuário não sabe que endereços não puderam ser carregados. Pode prosseguir com formulário vazio achando que está tudo normal.

**Arquivos:**
- `store/src/pages/CheckoutPage.tsx:283-284`

**Correção sugerida:**
Adicionar toast de erro informando que endereços não puderam ser carregados.

---

## ÁRVORE DE DEPENDÊNCIA DAS CORREÇÕES

```
BUG#1 (frontend) — isolado, sem dependências
BUG#2 (backend) — isolado, sem dependências
BUG#3 (backend) — isolado, mas idealmente após BUG#5
BUG#4 (backend) — DEPENDE de BUG#2 corrigido (senão o serviceId continuará não numérico)
BUG#5 (backend) — isolado, mas complementar a BUG#2 e BUG#3
BUG#6 (frontend) — isolado
BUG#7 (frontend) — isolado
```

## FLUXO DE DADOS COMPLETO DO ERRO (CRÍTICO)

```
CartDrawer envia cepCode (BUG#1)
  → CheckoutPage recebe cep = undefined
    → initCheckout NÃO chama handleCalculateShipping (BUG#1)
      → Usuário digita CEP manual → API /shipping/quotes
        → MelhorEnvioDriver perde id (BUG#2)
          → Frontend recebe ShippingOption.id = "Correios PAC"
            → Frontend envia serviceId = "Correios PAC"
              → OrderService.createOrder armazena shippingServiceId = "Correios PAC" (BUG#5)
                → Recalculo de frete falha (OU usa nome como fallback) (BUG#3)
                  → MelhorEnvioGatewayAdapter tenta Integer.parseInt("Correios PAC") → CRASH (BUG#4)
```

## ARQUIVOS RELEVANTES (para consulta)

**Frontend:**
- `store/src/components/CartDrawer.tsx` — navigate state key
- `store/src/pages/CheckoutPage.tsx` — destructure, initCheckout, handleCalculateShipping, handleSubmit
- `store/src/services/orderService.ts` — createOrder, calculateShipping
- `store/src/types/order.ts` — ShippingOption, CreateOrderData
- `store/src/utils/shippingUtils.ts` — filterShippingOptions

**Backend:**
- `backend/.../MelhorEnvioDriver.java` — filtragem perde id
- `backend/.../ShippingService.java` — quote(), fallback id→name
- `backend/.../OrderService.java` — createOrder, recalculo
- `backend/.../MelhorEnvioGatewayAdapter.java` — parseInt crash
- `backend/.../ShippingController.java` — endpoint /shipping/quotes
- `backend/.../CheckoutController.java` — endpoint /checkout
- `backend/.../CheckoutService.java` — orquestrador checkout
- `backend/.../ShippingQuoteRequest.java` — DTO do /shipping/quotes
- `backend/.../CheckoutShippingRequest.java` — DTO do shipping no checkout
- `backend/.../ShippingOptionVO.java` — record de domínio
- `backend/.../ShippingOptionResponse.java` — DTO de resposta (id via @JsonProperty)

---

# [x] Tarefa: Infinite Scroll na Loja (ShopPage + CategoryPage)

## Contexto
A página `/loja-de-artigos-religiosos` (`ShopPage`) e `/categoria/:slug` (`CategoryPage`) carregam **todos os produtos de uma vez** em uma única chamada `GET /api/products` **sem parâmetros `page`/`size`**. O backend já suporta paginação via Spring `Pageable` (`ProductController.getAll()` aceita `page`, `size`, `sort`), mas o frontend nunca envia esses parâmetros.

**Problema:**
- `store/src/services/productService.ts:115-134` — `getProducts()` não envia `page`/`size`
- `store/src/pages/ShopPage.tsx:49-52` — chamada sem paginação
- `store/src/pages/CategoryPage.tsx` — mesmo padrão

**Referências no projeto:**
- `dashboard/src/pages/products/ProductsPage.tsx:75-111` — infinite scroll com scroll event
- `store/src/services/blog.service.ts:96-113` — `PaginatedResponse<T>` e envio de `page`/`size`

## Especificação Técnica

### 1. Adicionar `PaginatedResponse<T>` em `productService.ts`
Reutilizar o mesmo tipo genérico do `blog.service.ts`:
```typescript
export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}
```

### 2. Estender `ProductFilters` com `page`/`size`
```typescript
export interface ProductFilters {
  categoryId?: string;
  category?: string;
  slug?: string;
  sort?: string;
  search?: string;
  page?: number;
  size?: number;
}
```

### 3. Modificar `productService.getProducts()`
- Enviar `page` e `size` como query params quando presentes
- Retornar `PaginatedResponse<Product>` em vez de `Product[]`
- Extrair `response.data` como `PaginatedResponse` (já que o backend Spring retorna `Page` com `content`, `totalPages`, `number`, `size`, `totalElements`)
- Manter compatibilidade: se `page` não for enviado, manter comportamento atual (retornar array plano via `response.data?.content`)

### 4. Implementar infinite scroll na `ShopPage.tsx`
**Page size:** 20 produtos  
**Detecção:** Scroll event + throttle  

**Estados a adicionar:**
- `page: number` — página atual
- `allProducts: Product[]` — acumula todos os produtos carregados (substitui `products`)
- `hasMore: boolean` — se há mais páginas (`page + 1 < totalPages`)
- `isLoadingMore: boolean` — indicador de carregamento da próxima página
- `isInitialLoading: boolean` — loading da primeira carga (substitui `loading`)

**Fluxo:**
1. **Carga inicial** (`useEffect` de filtros/sort): resetar `page = 0`, `allProducts = []`, `hasMore = true`, chamar `getProducts({ page: 0, size: 20, ... })`, setar `allProducts` com `response.content`, `hasMore` com `page + 1 < totalPages`
2. **Carregar mais** (função `loadMore`): incrementar `page`, chamar `getProducts({ page, size: 20, ... })`, fazer **append**: `setAllProducts(prev => [...prev, ...response.content])`, atualizar `hasMore`
3. **Scroll handler**: mesmo padrão do dashboard — verificar `scrollHeight - scrollTop <= clientHeight + 50`, chamar `loadMore()` se `!isLoadingMore && hasMore`
4. **Reset ao mudar filtro**: toda vez que `categoryFilter` ou `sortFilter` mudar, resetar tudo (já ocorre via `useEffect`)

**Renderização:**
- Manter grid de `<ProductCard>` usando `allProducts`
- Após o grid, adicionar elemento sentinela com spinner (`<Loader2>`) visível quando `isLoadingMore`
- Quando `hasMore === false`, não exibir spinner

### 5. Aplicar mesma lógica na `CategoryPage.tsx`
Mesmos estados, mesmo scroll handler, mesmo padrão.

### 6. Ajustar `flattenProducts` se necessário
Verificar se `productUtils.ts:flattenProducts` precisa de ajustes — atualmente recebe `Product[]` e retorna `Product[]`. Com paginação, cada lote já vem do backend pronto, então `flattenProducts` deve continuar funcionando normalmente (aplica client-side search token se houver).

### 7. Atualizar testes unitários
`store/src/pages/ShopPage.test.tsx`:
- Mock do `getProducts` deve retornar `{ content: Product[], totalPages: number, number: number, size: number, totalElements: number }`
- Ajustar mock atual (linha 69-75) para retornar objeto paginado
- Testes existentes devem continuar passando sem alteração de lógica

### 8. E2E tests
Os testes em `store/tests-e2e/catalog-products.spec.ts:429` e `store/tests-e2e/catalog-complete.spec.ts:171` já testam paginação via scroll + botão "Carregar mais". Com a implementação, esses testes **passarão a executar de fato** a validação (atualmente pulam silenciosamente porque o botão não existe). Nenhuma modificação necessária.

## Backend
O backend **não precisa de modificações** — `ProductController.getAll()` já aceita `Pageable`, e todos os métodos do `ProductGateway` usam `Page<Product>`. Os parâmetros `page`, `size` são automáticos via Spring.

## Arquivos a modificar
- `store/src/services/productService.ts` — adicionar `PaginatedResponse`, estender `ProductFilters`, modificar `getProducts()`
- `store/src/pages/ShopPage.tsx` — implementar infinite scroll
- `store/src/pages/CategoryPage.tsx` — implementar infinite scroll
- `store/src/pages/ShopPage.test.tsx` — ajustar mock

## Árvore de dependência
```
productService.ts (PaginatedResponse + page/size nos params)
  → ShopPage.tsx (infinite scroll com scroll event + throttle)
  → CategoryPage.tsx (mesma lógica)
  → ShopPage.test.tsx (ajuste de mock)
```

---

# [x] Tarefa: Sitemap Híbrido (Build + Serverless) para SEO

## Contexto
O sitemap atual em `public/sitemap.xml` é **estático** com apenas **13 URLs** (páginas institucionais). Estão ausentes:
- **Produtos** (`/produto/{slug}`) — core do e-commerce
- **Categorias** (`/categoria/{slug}`)
- **Blog posts** (`/blog/{slug}`)
- **Planos de assinatura** (`/assinaturas/{id}`)
- **12 páginas estáticas adicionais**: `/sobre`, `/etica`, `/faq`, `/beneficios`, `/politicas-de-envio`, `/trocas-e-devolucoes`, `/termos`, `/privacidade`, `/cookies`, `/buscar`, `/assinaturas`, `/blog`

O `robots.txt` já referencia corretamente `Sitemap: https://mundodearuanda.com.br/sitemap.xml`.

Catálogo: **100–1.000 produtos** (cabe em 1 sitemap, sem necessidade de sitemap index).

## Estratégia: Híbrida (Build-time + Serverless)

| Cenário | Geração | Quem serve |
|---|---|---|
| **Docker/Nginx** | `prebuild` → script gera `public/sitemap.xml` | Nginx serve o arquivo estático |
| **Vercel** | `prebuild` → script **não escreve** o arquivo (detecta `VERCEL` env) | Serverless function `api/sitemap.xml.ts` gera on-the-fly, cacheado no CDN |

## Especificação Técnica

### 1. Dependências a instalar
```bash
npm install --save-dev sitemap tsx
```
- `sitemap` — geração do XML (SitemapStream + streamToPromise)
- `tsx` — execução de TypeScript no Node durante build

### 2. Criar `scripts/generate-sitemap.ts`

**Shared module** — contém a lógica central de geração, reutilizável tanto pelo script de build quanto pela serverless function.

**Função exportada:**
```typescript
export async function generateSitemapXml(): Promise<string>
```

**Fluxo interno:**
1. Definir `BASE_URL = 'https://mundodearuanda.com.br'`
2. Extrair `VITE_API_URL` de `process.env` (fallback `http://localhost:8000`)
3. Criar `SitemapStream` com `hostname: BASE_URL`
4. Escrever **páginas estáticas** (~20 rotas com changefreq/priority fixos)
5. **Fetch produtos**: `GET {VITE_API_URL}/api/products` → `/produto/{slug}` (priority 0.8, changefreq weekly, lastmod: `product.updatedAt`)
6. **Fetch categorias**: `GET {VITE_API_URL}/api/categories` → `/categoria/{slug}` (priority 0.7, changefreq weekly)
7. **Fetch blog posts**: `GET {VITE_API_URL}/api/blog/posts?page=0&size=100` (paginar via `totalPages`) → `/blog/{slug}` (priority 0.6, changefreq weekly, lastmod: `post.updatedAt`)
8. **Fetch planos**: `GET {VITE_API_URL}/api/subscription-plans` → `/assinaturas/{id}` (priority 0.5, changefreq monthly)
9. End stream → converter para string XML via `streamToPromise`
10. Retornar string

**Execução como script principal (self-contained):**
- Chamar `generateSitemapXml()`
- Se `process.env.VERCEL` **não** existir → `fs.writeFileSync(path.resolve('./public/sitemap.xml'), xml)`
- Log de sucesso/erro

**Prioridades e frequências:**

| Rota | Changefreq | Priority | `lastmod` |
|---|---|---|---|
| `/` | daily | 1.0 | data atual |
| `/loja-de-artigos-religiosos` | daily | 0.9 | data atual |
| `/assinaturas` | weekly | 0.8 | data atual |
| `/blog` | weekly | 0.7 | data atual |
| `/sobre`, `/contato`, `/faq`, etc | monthly | 0.5–0.7 | data atual |
| `/termos`, `/privacidade`, `/cookies` | yearly | 0.3 | data atual |
| `/produto/{slug}` | weekly | 0.8 | `product.updatedAt` |
| `/categoria/{slug}` | weekly | 0.7 | data atual |
| `/blog/{slug}` | weekly | 0.6 | `post.updatedAt` |
| `/assinaturas/{id}` | monthly | 0.5 | data atual |

**Exclusões (não indexáveis):**
- `/perfil/*` — área logada
- `/carrinho`, `/checkout` — fluxo de compra
- `/redefinir-senha`, `/cancelar-inscricao`, `/verificar-newsletter` — one-time
- `/store` — redirect 301

### 3. Criar `api/sitemap.xml.ts`

Vercel serverless function que importa `generateSitemapXml` do script.
```typescript
import { generateSitemapXml } from '../scripts/generate-sitemap';

export default async function handler(req: Request, res: Response) {
  const xml = await generateSitemapXml();
  res.setHeader('Content-Type', 'application/xml');
  res.setHeader('Cache-Control', 'public, max-age=3600, s-maxage=86400');
  res.status(200).send(xml);
}
```

### 4. Modificar `package.json`
Adicionar script `prebuild` para executar a geração antes do build:
```json
"scripts": {
  "dev": "vite",
  "prebuild": "tsx scripts/generate-sitemap.ts",
  "build": "vite build",
  ...
}
```

### 5. Modificar `vercel.json`
Adicionar rewrite específica para `/sitemap.xml` **antes** do catch-all:
```json
{
  "redirects": [
    { "source": "/store", "destination": "/loja-de-artigos-religiosos", "statusCode": 301 }
  ],
  "rewrites": [
    { "source": "/sitemap.xml", "destination": "/api/sitemap.xml" },
    { "source": "/(.*)", "destination": "/index.html" }
  ]
}
```
**Nota:** A rewrite funciona porque o script de build detecta `process.env.VERCEL` e **não** escreve o arquivo em `public/`. Sem o arquivo estático, a rota resolve para a serverless function.

### 6. Verificar `public/robots.txt`
Já está correto:
```
Sitemap: https://mundodearuanda.com.br/sitemap.xml
```

## Arquivos a criar/modificar
| Arquivo | Ação | Finalidade |
|---|---|---|
| `store/scripts/generate-sitemap.ts` | **Criar** | Lógica central de geração (shared) |
| `store/api/sitemap.xml.ts` | **Criar** | Vercel serverless function |
| `store/package.json` | **Modificar** | Adicionar `prebuild` + dependências |
| `store/vercel.json` | **Modificar** | Roteamento do `/sitemap.xml` |
| `store/.gitignore` | **Verificar** | Garantir que `public/sitemap.xml` não seja versionado (é gerado no build) |

## Árvore de dependência
```
scripts/generate-sitemap.ts (lógica central)
  ├── usado por: prebuild → gera public/sitemap.xml (Docker/Nginx)
  └── usado por: api/sitemap.xml.ts → resposta on-the-fly (Vercel)
        └── vercel.json roteia /sitemap.xml → /api/sitemap.xml
```

---

# [x] Tarefa: Recomendação Híbrida Inteligente na Página do Produto (até 21 itens + carrossel)

## Contexto

A página `/produto/{slug}` (`ProductPage.tsx`) possui a seção **"Você também vai amar"** que atualmente busca apenas produtos da **mesma categoria** (`categoryId`) via `productService.getProducts({ categoryId })` e exibe no máximo **4 cards** em um grid estático.

**Limitações atuais:**
- Recomendação unidimensional (só categoria)
- Máximo 4 produtos
- Grid estático sem navegação horizontal
- Não considera avaliações, atributos (cor/tamanho) ou histórico do usuário

**Objetivo:** Substituir por um **motor de recomendação híbrido** que combina múltiplas fontes com pontuação de relevância, exibindo **até 21 produtos** em um **carrossel horizontal com setas**, tudo **frontend-only** (sem alterações no backend).

## Especificação Técnica

### 1. Criar `store/src/utils/recommendationEngine.ts`

Engine de recomendação híbrida que coleta candidatos de múltiplas fontes, calcula score de relevância e retorna os top N.

**Interface pública:**
```typescript
export interface RecommendationInput {
  productId: string;
  categoryId: string | null;
  currentVariant?: { color?: string; size?: string };
  userId?: string | null;
}

export interface ScoredProduct extends Product {
  relevanceScore: number;
}

export async function fetchRecommendations(
  input: RecommendationInput,
  maxResults: number = 21
): Promise<Product[]>
```

**Fontes de dados coletadas em paralelo (`Promise.all`):**

| Fonte | Endpoint | Condição | Peso base |
|---|---|---|---|
| **A — Mesma categoria** | `GET /api/products?categoryId=X&size=50` | `categoryId != null` | `+10` |
| **B — Histórico do usuário** | `GET /history/my` → extrair `categoryId` distintos → `GET /api/products?categoryId=Y&size=20` (por cat) | `userId != null` | `+6` |

**Algoritmo de pontuação de relevância (por candidato):**

```typescript
function calculateScore(
  candidate: Product,
  currentCategoryId: string | null,
  currentVariant?: { color?: string; size?: string },
  historyCategoryIds?: Set<string>
): number {
  let score = 0;

  // Mesma categoria
  if (candidate.categoryId === currentCategoryId) score += 10;

  // Categoria visitada no histórico
  if (historyCategoryIds?.has(candidate.categoryId ?? '')) score += 6;

  // Atributos similares (cor/tamanho da variante de capa)
  const coverVariant = candidate.variants?.find(v => v.isMain) || candidate.variants?.[0];
  if (coverVariant) {
    if (currentVariant?.color && coverVariant.color === currentVariant.color) score += 5;
    if (currentVariant?.size && coverVariant.size === currentVariant.size) score += 3;
  }

  // Qualidade (rating + reviews)
  if (candidate.averageRating != null && candidate.averageRating >= 4.0) score += 4;
  if (candidate.totalReviews != null && candidate.totalReviews > 0) score += 2;

  return score;
}
```

**Fluxo completo:**
1. Se `categoryId` existe → `getProducts({ categoryId, size: 50 })` → candidatesA
2. Se `userId` existe → `orderService.history.get()` → extrair `categoryId` dos produtos visitados → para cada categoria distinta → `getProducts({ categoryId, size: 20 })` → candidatesB (paralelo)
3. Mesclar `[...candidatesA, ...candidatesB]`
4. Deduplicar por `product.id` (manter a primeira ocorrência)
5. Excluir o produto atual (`productId`)
6. Para cada candidato, calcular `relevanceScore`
7. Ordenar por `relevanceScore` decrescente
8. Pegar os top `maxResults` (21)
9. Mapear via `toRecommendationCard()` para usar slug da variante de capa
10. Retornar `Product[]`

**Edge cases:**
- `categoryId == null`: pular fonte A, usar só histórico
- `userId == null`: pular fonte B, usar só mesma categoria
- Histórico vazio: pular fonte B
- Nenhum candidato encontrado: retornar array vazio

### 2. Criar `store/src/components/RecommendationCarousel.tsx`

Carrossel horizontal baseado no padrão `FeaturedCarousel` já existente no projeto.

**Comportamento:**
- Usa a mesma arquitetura de **clones + `translate3d` + `transition`** (sem lib externa)
- Itens por viewport (espelha breakpoints Tailwind): **2** (< 640px), **3** (≥ 640px), **5** (≥ 1024px)
- Setas `ChevronLeft` / `ChevronRight` com estilo idêntico ao `FeaturedCarousel`
- Transição de 450ms com `ease`
- Loop infinito apenas quando `length > itemsPerView`; caso contrário, exibe centralizado sem loop
- Se `products.length === 0`, retorna `null`
- Acessibilidade: `aria-label` nos botões

**Props:**
```typescript
interface RecommendationCarouselProps {
  products: Product[];
}
```

**Reutiliza:**
- `ProductCard` para cada slide
- `itemsForWidth` e `wrapIndex` de `FeaturedCarousel.utils.ts`
- `no-scrollbar` CSS class

### 3. Modificar `ProductPage.tsx`

**O que muda:**

| Atual | Novo |
|---|---|
| `const [recommendations, setRecommendations] = useState<Product[]>([])` | Mesmo estado, sem limite fixo |
| `const [loadingRecs, setLoadingRecs]` | Mesmo estado |
| Chamada direta `productService.getProducts({ categoryId: data.categoryId })` no `useEffect` principal | Chamada para `fetchRecommendations()` do engine |
| `recs.slice(0, 4)` | Engine já retorna top 21 |
| Grid estático `<div className="grid grid-cols-2 md:grid-cols-4 gap-6">` | `<RecommendationCarousel products={recommendations} />` |
| Grid vazio sem carrossel | Carrossel com navegação |

**Detalhes da modificação no `useEffect`:**
```typescript
// Substituir o bloco atual (linhas 144-161) por:
setLoadingRecs(true);
try {
  const recs = await fetchRecommendations({
    productId: data.id,
    categoryId: data.categoryId,
    currentVariant: currentVariant ?? undefined,
    userId: user?.id,
  });
  setRecommendations(recs);
} catch (error) {
  console.error('[Recommendations]', error);
  setRecommendations([]);
}
setLoadingRecs(false);
```

**Renderização (substituir seção atual linhas 1089-1108):**
```tsx
<section className="space-y-12">
  <div className="text-center">
    <h2 className="font-playfair text-[32px] text-[var(--azul-profundo)] mb-2 uppercase tracking-[0.2em] font-medium">Você também vai amar</h2>
    <div className="h-[2px] w-24 bg-[#3483fa] mx-auto" />
  </div>

  {loadingRecs ? (
    <div className="flex justify-center py-12">
      <Spinner className="text-[#3483fa]" />
    </div>
  ) : recommendations.length > 0 ? (
    <RecommendationCarousel products={recommendations} />
  ) : (
    <p className="text-center text-gray-400 font-lato text-xs uppercase tracking-widest">
      Sem recomendações para este item no momento.
    </p>
  )}
</section>
```

### 4. Testes

#### `store/src/utils/recommendationEngine.test.ts`

**Cenários:**
1. **Mesma categoria**: 10 produtos da mesma categoria → todos recebem `+10`, retorna top 21
2. **Com histórico**: mock `orderService.history.get()` → produtos de 2 categorias → engine adiciona `+6` para essas categorias
3. **Com atributos similares**: variante atual tem `color: 'azul'` → candidato com `color: 'azul'` recebe `+5`
4. **Deduplicação**: mesmo produto aparece na fonte A e B → mantido apenas uma vez
5. **Exclusão do produto atual**: produto visitado não aparece nas recomendações
6. **Sem categoryId e sem userId**: retorna array vazio
7. **Sem variante de capa**: `toRecommendationCard` devolve produto inalterado, engine não quebra
8. **Score sorting**: produtos com maior score vêm primeiro

#### `store/src/components/RecommendationCarousel.test.tsx`

Adaptado de `FeaturedCarousel.test.tsx`:
1. Renderiza carrossel com N produtos (N > itemsPerView)
2. Navegação com setas
3. Loop infinito (volta ao início após o último)
4. `products.length === 0` → retorna `null`
5. `products.length <= itemsPerView` → não exibe setas

#### Regressão em `ProductPage.test.tsx`

Ajustar mock do `productService.getProducts` se necessário (mas o engine agora chama `productService.getProducts` internamente, então o mock permanece válido). Adicionar mock do `orderService.history.get` para cenários com usuário logado.

## Arquivos a criar/modificar

| Arquivo | Ação | Finalidade |
|---|---|---|
| `store/src/utils/recommendationEngine.ts` | **Criar** | Motor de recomendação híbrido |
| `store/src/utils/recommendationEngine.test.ts` | **Criar** | Testes unitários do engine |
| `store/src/components/RecommendationCarousel.tsx` | **Criar** | Carrossel horizontal com setas |
| `store/src/components/RecommendationCarousel.test.tsx` | **Criar** | Testes do carrossel |
| `store/src/pages/ProductPage.tsx` | **Modificar** | Usar engine + carrossel |

**Nenhuma alteração no backend.** Todos os endpoints utilizados já existem.

## Árvore de dependência

```
recommendationEngine.ts (coleta + scoring)
  ├── productService.getProducts() — endpoint existente
  └── orderService.history.get() — endpoint existente
        └── usado por: ProductPage.tsx (fetchRecommendations)
              └── RecommendationCarousel.tsx (renderização)
```

---

# [-] Tarefa: Integração Completa Melhor Envio — Etiquetas, Rastreio e Dashboard

## Metodologia
- Workflow: BD → tests backend → backend → tests frontend → frontend (fonte da verdade)
- Nunca modificar testes sem autorização explícita
- TDD: escrever testes ANTES da implementação (testes devem falhar inicialmente)
- Toda nova chamada à API do Melhor Envio deve usar `curl` via subprocesso (WAF bloqueia Java HTTP clients)

## Contexto — Problemas Detectados na Implementação Atual

### 1. Fluxo de Geração de Etiqueta Incorreto

A API do Melhor Envio exige 3 passos após o checkout para obter uma etiqueta pronta:

```
checkout → generate → print
```

O código atual pula o passo `generate` (`POST /api/v2/me/shipment/generate`) e chama `print` direto. A label pode não estar pronta para impressão.

### 2. Tracking Code Nunca é Capturado

`ShippingAutomationService.automateShipping()` executa `addToCart → checkout → generateLabelUrl`, mas **nunca busca o código de rastreio** da etiqueta comprada. O response do checkout ou o endpoint `GET /api/v2/me/orders/{id}` contém o tracking, mas é descartado.

### 3. Interface ShippingGateway Muito Limitada

A interface atual (`ShippingGateway.java`) expõe apenas 3 métodos:
- `addToCart()` → retorna `Optional<String>` (ID externo)
- `checkout()` → retorna `boolean`
- `generateLabelUrl()` → retorna `Optional<String>` (URL de impressão)

Faltam métodos para: gerar label, capturar tracking, consultar saldo, cancelar, etc.

### 4. Dashboard sem Controle Manual

- `OrderDetailModal` exibe tracking e label como **apenas leitura**
- Não há input para adicionar tracking code manualmente
- Não há botão para gerar etiqueta manualmente
- Não há visualização/pré-visualização da etiqueta
- Saldo da carteira Melhor Envio não é exibido

### 5. Store Exibe Tracking, Mas ele Nunca é Preenchido

A `OrderDetailPage.tsx` já renderiza `trackingCode` (linhas 379-386). O problema é que `trackingCode` está sempre vazio porque a automação nunca o captura.

---

## Referência da API Melhor Envio

Documentação oficial: https://docs.melhorenvio.com.br/reference

| Funcionalidade | Endpoint | Método | Status Atual |
|---|---|---|---|
| Calcular frete | `/api/v2/me/shipment/calculate` | POST | ✅ Implementado |
| Inserir no carrinho | `/api/v2/me/cart` | POST | ✅ Implementado |
| Inserir logística reversa | `/api/v2/me/cart` (com `reverse: true`) | POST | ✅ Implementado |
| Compra de fretes (checkout) | `/api/v2/me/shipment/checkout` | POST | ✅ Implementado |
| **Geração de etiquetas** | `/api/v2/me/shipment/generate` | POST | ❌ **Não existe** |
| Impressão de etiquetas | `/api/v2/me/shipment/print` | POST | ✅ Implementado |
| **Impressão em arquivo** | `/api/v2/me/imprimir/{formato}/{id}` | GET | ❌ **Não existe** |
| **Pré-visualização** | `/api/v2/me/shipment/preview` | POST | ❌ **Não existe** |
| **Impressão DACE** | `/api/v2/me/imprimir/dace/{formato}/{order_id}` | GET | ❌ **Não existe** |
| **Pesquisar etiqueta** | `/api/v2/me/orders/search?q=...` | GET | ❌ **Não existe** |
| **Listar etiquetas** | `/api/v2/me/orders` | GET | ❌ **Não existe** |
| **Info de etiqueta** | `/api/v2/me/orders/{id}` | GET | ❌ **Não existe** |
| **Verificar cancelamento** | `/api/v2/me/shipment/cancellable` | POST | ❌ **Não existe** |
| **Cancelamento** | `/api/v2/me/shipment/cancel` | POST | ❌ **Não existe** |
| **Status (tracking)** | `/api/v2/me/shipment/tracking` | POST | ❌ **Não existe** |
| **Saldo do usuário** | `/api/v2/me/balance` | GET | ❌ **Não existe** |
| Inserir saldo | `/api/v2/me/balance` | POST | ❌ Não implementar |
| Listar carrinho | `/api/v2/me/cart` | GET | ❌ Não necessário |
| Info item carrinho | `/api/v2/me/cart/{id}` | GET | ❌ Não necessário |
| Remover do carrinho | `/api/v2/me/cart/{id}` | DELETE | ❌ Não necessário |

---

## Fase 1 — Correção do Pipeline de Etiqueta + Captura de Tracking (Backend)

### Objetivo
Corrigir o fluxo de geração de etiquetas para seguir o contrato oficial da API e capturar o código de rastreio automaticamente após a compra da etiqueta.

### 1.1 ShippingGateway.java — Interface

**Arquivo:** `backend/src/main/java/.../domain/shipping/gateway/ShippingGateway.java`

Adicionar métodos à interface:

```java
/**
 * Gera a etiqueta após o checkout. Passo obrigatório antes da impressão.
 * @param shippingExternalId O ID externo do frete (retornado pelo addToCart)
 * @return true se a geração foi bem-sucedida
 */
boolean generateLabel(String shippingExternalId);

/**
 * Captura o código de rastreio da transportadora para uma etiqueta.
 * @param shippingExternalId O ID externo do frete
 * @return O código de rastreio, se disponível
 */
Optional<String> fetchTrackingCode(String shippingExternalId);
```

### 1.2 MelhorEnvioClient.java — Novos Endpoints via curl

**Arquivo:** `backend/src/main/java/.../infrastructure/shipping/melhorenvio/MelhorEnvioClient.java`

Adicionar 3 novos métodos:

```java
/**
 * POST /api/v2/me/shipment/generate — Gera a etiqueta após checkout.
 * Etiqueta gerada tem validade de 20 dias.
 */
public Map<String, Object> generate(String baseUrl, String token, Map<String, Object> payload)

/**
 * GET /api/v2/me/orders/{id} — Retorna informações completas da etiqueta,
 * incluindo tracking code, status, protocolo, etc.
 */
public Map<String, Object> getOrderInfo(String baseUrl, String token, String orderId)

/**
 * POST /api/v2/me/shipment/tracking — Retorna o status do ciclo de vida
 * das etiquetas (tracking da transportadora).
 */
public Map<String, Object> getTracking(String baseUrl, String token, Map<String, Object> payload)
```

**Implementação:** Todos seguem o mesmo padrão `curlPost()` existente. O `generatePrint` atual (que faz `POST /api/v2/me/shipment/print`) permanece inalterado.

### 1.3 MelhorEnvioGatewayAdapter.java — Implementação

**Arquivo:** `backend/src/main/java/.../infrastructure/shipping/melhorenvio/adapter/MelhorEnvioGatewayAdapter.java`

Implementar os 2 novos métodos da interface:

- `generateLabel(String shippingExternalId)`:
  ```java
  Map<String, Object> payload = Map.of("orders", List.of(shippingExternalId));
  client.generate(baseUrl, token, payload); // POST /api/v2/me/shipment/generate
  return true;
  ```

- `fetchTrackingCode(String shippingExternalId)`:
  ```java
  Map<String, Object> orderInfo = client.getOrderInfo(baseUrl, token, shippingExternalId);
  // GET /api/v2/me/orders/{shippingExternalId}
  // Response contém "tracking" com o código de rastreio
  return Optional.ofNullable((String) orderInfo.get("tracking"));
  ```
  
  **Fallback:** Se `orderInfo` não tiver tracking, tentar `POST /api/v2/me/shipment/tracking`.

### 1.4 ShippingAutomationService.java — Novo Pipeline

**Arquivo:** `backend/src/main/java/.../application/service/order/ShippingAutomationService.java`

Substituir o pipeline atual por:

```
1. addToCart()               → salva shippingIdExternal
2. checkout()                → COMPRA a etiqueta (desconta saldo)
3. generateLabel()   [NOVO]  → GERA a etiqueta (POST /generate)
4. generateLabelUrl()        → URL de impressão (POST /print)
5. fetchTrackingCode() [NOVO] → captura tracking (GET /orders/{id})
6. order.setTrackingCode()   → salva no banco
7. orderRepository.save()    → persiste
```

**Alteração na lógica de `automateShipping()`:**

```java
// Após checkout bem-sucedido:
if (success) {
    // 1. Gerar etiqueta (necessário antes de imprimir)
    shippingGateway.generateLabel(order.getShippingIdExternal());
    
    // 2. Gerar URL de impressão
    shippingGateway.generateLabelUrl(order.getShippingIdExternal())
        .ifPresent(order::setLabelUrlMe);
    
    // 3. Capturar tracking code
    shippingGateway.fetchTrackingCode(order.getShippingIdExternal())
        .ifPresent(order::setTrackingCode);
}
```

### 1.5 Testes — Atualização

**Arquivo:** `backend/src/test/.../ShippingAutomationServiceDDTTest.java`

- Adicionar mock para `generateLabel()` e `fetchTrackingCode()`
- Atualizar cenários T01, T02, T10, T11 para incluir os novos passos
- Novos cenários:
  - **T12**: `generateLabel()` falha → continua sem label URL
  - **T13**: `fetchTrackingCode()` retorna vazio → continua sem tracking

**Arquivo:** `backend/src/test/.../MelhorEnvioGatewayAdapter.java` (NOVO)

Criar teste unitário para `MelhorEnvioGatewayAdapterDDTTest`:
- Mock do `MelhorEnvioClient` + `MelhorEnvioAuthService`
- Cenários:
  - **T01**: `generateLabel()` com sucesso → retorna true
  - **T02**: `generateLabel()` com exception → retorna false
  - **T03**: `fetchTrackingCode()` com tracking no response → retorna Optional.of(code)
  - **T04**: `fetchTrackingCode()` sem tracking → retorna Optional.empty()
  - **T05**: `fetchTrackingCode()` com exception → retorna Optional.empty()

### Esquema de Dados

Nenhuma migration necessária. Colunas já existem na tabela `orders`:
- `tracking_code` (VARCHAR) — será populado pelo `fetchTrackingCode()`
- `label_url_me` (VARCHAR) — já populado
- `shipping_id_external` (VARCHAR) — já populado

### Árvore de Dependência — Fase 1

```
MelhorEnvioClient.java (generate + getOrderInfo + getTracking)
  → ShippingGateway.java (interface: generateLabel + fetchTrackingCode)
    → MelhorEnvioGatewayAdapter.java (implementação)
      → ShippingAutomationService.java (novo pipeline)
        → ShippingAutomationServiceDDTTest.java (mock dos novos métodos)
        → MelhorEnvioGatewayAdapterDDTTest.java (NOVO)
```

---

## Fase 2 — Endpoints Administrativos e Saldo (Backend)

### Objetivo
Criar endpoints REST para que o Dashboard possa gerenciar etiquetas manualmente e consultar saldo da carteira Melhor Envio.

### 2.1 Novo Serviço: MelhorEnvioAdminService

**Arquivo:** `backend/src/main/java/.../application/service/shipping/MelhorEnvioAdminService.java` (NOVO)

Serviço dedicado para operações administrativas do Melhor Envio:

| Método | Descrição |
|---|---|
| `getBalance()` | `GET /api/v2/me/balance` → retorna `{ balance: BigDecimal, currency: "BRL" }` |
| `getLabelInfo(String orderId)` | `GET /api/v2/me/orders/{orderId}` → retorna dados completos da etiqueta |
| `generateLabel(UUID orderId)` | Gera etiqueta para pedido (chama `automateShipping`) |
| `printLabel(String orderId, String format)` | `GET /api/v2/me/imprimir/{format}/{orderId}` → URL do arquivo |
| `previewLabel(String orderId)` | `POST /api/v2/me/shipment/preview` → URL de pré-visualização |
| `cancelLabel(String orderId, String reason)` | `POST /api/v2/me/shipment/cancel` → cancela etiqueta |
| `checkCancellable(String orderId)` | `POST /api/v2/me/shipment/cancellable` → verifica se pode cancelar |
| `printDace(String orderId, String format)` | `GET /api/v2/me/imprimir/dace/{format}/{orderId}` → URL do DACE |
| `getTracking(String orderId)` | `POST /api/v2/me/shipment/tracking` → status atual |
| `searchOrder(String query)` | `GET /api/v2/me/orders/search?q={query}` → busca etiquetas |

**Observação:** Toda comunicação com a API do Melhor Envio usa `MelhorEnvioClient` (curl), nunca HTTP Java direto.

### 2.2 DTOs

#### `MelhorEnvioBalanceResponse.java` (NOVO)
```java
public record MelhorEnvioBalanceResponse(BigDecimal balance, String currency) {}
```

#### `MelhorEnvioLabelResponse.java` (NOVO)
```java
public record MelhorEnvioLabelResponse(
    String id, String status, String trackingCode, String protocol,
    String labelUrl, String previewUrl, String error, String message
) {}
```

#### `MelhorEnvioCancelRequest.java` (NOVO)
```java
public record MelhorEnvioCancelRequest(String orderId, String description) {}
```

#### `AdminOrderShippingRequest.java` (NOVO)
```java
public record AdminOrderShippingRequest(
    String trackingCode,
    String labelUrlCustom
) {}
```

### 2.3 AdminOrderController — Novos Endpoints

**Arquivo:** `backend/src/main/java/.../api/admin/AdminOrderController.java`

Adicionar endpoints (todos `@PreAuthorize("hasRole('ADMIN')")`):

| Método | Rota | Descrição |
|---|---|---|
| `PATCH` | `/api/admin/orders/{id}/shipping` | Atualiza tracking code e/ou label custom |
| `GET` | `/api/admin/orders/{id}/melhor-envio/balance` | Saldo da carteira ME |
| `POST` | `/api/admin/orders/{id}/melhor-envio/generate` | Gera etiqueta manualmente |
| `GET` | `/api/admin/orders/{id}/melhor-envio/print?format=pdf` | URL de impressão em arquivo |
| `POST` | `/api/admin/orders/{id}/melhor-envio/preview` | URL de pré-visualização |
| `POST` | `/api/admin/orders/{id}/melhor-envio/cancel` | Cancela etiqueta |
| `GET` | `/api/admin/orders/{id}/melhor-envio/tracking` | Status atual da etiqueta |
| `GET` | `/api/admin/orders/{id}/melhor-envio/dace?format=pdf` | DACE |

### 2.4 OrderService — Atualização Manual de Shipping

**Arquivo:** `backend/src/main/java/.../application/service/order/OrderService.java`

```java
@Transactional
public Order updateOrderShipping(UUID orderId, AdminOrderShippingRequest request) {
    Order order = orderRepository.findById(orderId.toString())
        .orElseThrow(() -> new NotFoundException("Pedido não encontrado"));
    
    if (request.trackingCode() != null) {
        order.setTrackingCode(request.trackingCode());
    }
    if (request.labelUrlCustom() != null) {
        order.setLabelUrlCustom(request.labelUrlCustom());
    }
    
    return orderRepository.save(order);
}
```

### 2.5 Testes

| Arquivo | Cenários |
|---|---|
| `MelhorEnvioAdminServiceDDTTest.java` (NOVO) | T01-T08: balance, generate, print, preview, cancel, cancellable, tracking, search |
| `AdminOrderControllerShippingDDTTest.java` (NOVO) | T01-T03: update shipping, label generation, falta de permissão |
| `OrderServiceShippingDDTTest.java` (NOVO) | T01-T03: update tracking, update label custom, pedido não encontrado |

### Árvore de Dependência — Fase 2

```
MelhorEnvioClient.java (novos endpoints: balance, printFile, preview, cancel, etc.)
  → MelhorEnvioAdminService.java (orquestração)
    → AdminOrderController.java (endpoints REST)
      → AdminOrderShippingRequest.java (DTO)
      → MelhorEnvioBalanceResponse.java, MelhorEnvioLabelResponse.java (DTOs)
    → OrderService.updateOrderShipping()
      → Testes DDT (3 novos arquivos)
```

---

## Fase 3 — Dashboard: Gerenciamento de Envio (Frontend)

### Objetivo
Implementar UI no Dashboard para gerenciar etiquetas manualmente: gerar, visualizar, imprimir, adicionar tracking, cancelar.

### 3.1 OrderService.ts — Novos Métodos

**Arquivo:** `dashboard/src/services/OrderService.ts`

```typescript
export const OrderService = {
  // ... métodos existentes ...

  /** Atualiza dados de envio manualmente (tracking, label custom) */
  updateShipping: async (id: string, data: { trackingCode?: string; labelUrlCustom?: string }) => {
    return await api.patch(`/admin/orders/${id}/shipping`, data);
  },

  /** Consulta saldo da carteira Melhor Envio para um pedido */
  getBalance: async (id: string): Promise<{ balance: number; currency: string }> => {
    const { data } = await api.get(`/admin/orders/${id}/melhor-envio/balance`);
    return data;
  },

  /** Gera etiqueta manualmente (aciona automação) */
  generateLabel: async (id: string): Promise<void> => {
    await api.post(`/admin/orders/${id}/melhor-envio/generate`);
  },

  /** URL de impressão da etiqueta em arquivo */
  printLabel: async (id: string, format: 'pdf' | 'zpl' | 'jpeg' = 'pdf'): Promise<string> => {
    const { data } = await api.get(`/admin/orders/${id}/melhor-envio/print`, { params: { format } });
    return data.url;
  },

  /** Pré-visualização da etiqueta */
  previewLabel: async (id: string): Promise<string> => {
    const { data } = await api.post(`/admin/orders/${id}/melhor-envio/preview`);
    return data.url;
  },

  /** Cancela etiqueta */
  cancelLabel: async (id: string, reason: string): Promise<void> => {
    await api.post(`/admin/orders/${id}/melhor-envio/cancel`, { description: reason });
  },

  /** Consulta status atual da etiqueta */
  getTrackingStatus: async (id: string): Promise<{ status: string; trackingCode: string }> => {
    const { data } = await api.get(`/admin/orders/${id}/melhor-envio/tracking`);
    return data;
  },

  /** Imprime DACE */
  printDace: async (id: string, format: 'pdf' | 'zpl' | 'jpeg' = 'pdf'): Promise<string> => {
    const { data } = await api.get(`/admin/orders/${id}/melhor-envio/dace`, { params: { format } });
    return data.url;
  },
};
```

### 3.2 OrderDetailModal.tsx — Seção "Gerenciar Envio"

**Arquivo:** `dashboard/src/pages/orders/OrderDetailModal.tsx`

Adicionar nova seção na área de "Logística e Documentação" (após a linha 448):

#### Layout da Nova Seção

```
┌─────────────────────────────────────────────────────────┐
│ 🚚 Gerenciar Envio Melhor Envio                         │
│                                                          │
│ Saldo da Carteira: R$ 150,00                             │
│                                                          │
│ ┌─────────────────────────────────────────────────┐     │
│ │ 📄 Etiqueta                                      │     │
│ │                                                  │     │
│ │ [Gerar Etiqueta]  [Pré-visualizar]  [Imprimir ∨] │     │
│ │                                      ├─ PDF      │     │
│ │                                      ├─ ZPL      │     │
│ │                                      └─ JPEG     │     │
│ │                                                  │     │
│ │ Status: Liberada / Pendente / Postada / Entregue  │     │
│ │ Tracking: AB123456789BR                           │     │
│ │ [🔄 Atualizar Status]                             │     │
│ └─────────────────────────────────────────────────┘     │
│                                                          │
│ ┌─────────────────────────────────────────────────┐     │
│ │ 📝 Dados Manuais                                 │     │
│ │                                                  │     │
│ │ Código de Rastreio: [__________________] [Salvar]│     │
│ │ URL da Etiqueta Custom: [________________] [Salvar]│     │
│ │                                                  │     │
│ │ DACE: [Imprimir DACE]                            │     │
│ └─────────────────────────────────────────────────┘     │
│                                                          │
│ ┌─────────────────────────────────────────────────┐     │
│ │ ❌ Cancelamento                                  │     │
│ │                                                  │     │
│ │ [Verificar se pode cancelar]                     │     │
│ │ Motivo: [______________________]                 │     │
│ │ [Cancelar Etiqueta]                              │     │
│ └─────────────────────────────────────────────────┘     │
└─────────────────────────────────────────────────────────┘
```

#### Estados do Componente

```typescript
const [meBalance, setMeBalance] = useState<number | null>(null);
const [meLoading, setMeLoading] = useState(false);
const [meLabelInfo, setMeLabelInfo] = useState<{ status: string; trackingCode: string } | null>(null);
const [manualTracking, setManualTracking] = useState(order.trackingCode || '');
const [manualLabelUrl, setManualLabelUrl] = useState(order.labelUrlCustom || '');
const [showPrintDropdown, setShowPrintDropdown] = useState(false);
const [cancelReason, setCancelReason] = useState('');
const [cancelPossible, setCancelPossible] = useState<boolean | null>(null);
```

#### Fluxo de Interação

1. **Ao abrir o modal** (se provider = "Melhor Envio"):
   - Fetch `getBalance(orderId)` → exibe saldo
   - Se `order.shippingIdExternal` existir, fetch `getTrackingStatus(orderId)` → exibe status atual

2. **"Gerar Etiqueta"** → `generateLabel(orderId)` → recarrega dados do pedido → exibe labelUrl + tracking

3. **"Pré-visualizar"** → `previewLabel(orderId)` → abre URL em nova aba

4. **"Imprimir"** (dropdown) → `printLabel(orderId, format)` → abre URL em nova aba ou faz download

5. **"Salvar" tracking manual** → `updateShipping(orderId, { trackingCode })` → atualiza estado local

6. **"Salvar" label custom** → `updateShipping(orderId, { labelUrlCustom })` → atualiza estado local

7. **"Verificar se pode cancelar"** → API `cancellable` → exibe "Pode cancelar" ou "Não pode mais cancelar"

8. **"Cancelar Etiqueta"** → confirmation modal → `cancelLabel(orderId, reason)` → recarrega

9. **"Imprimir DACE"** → `printDace(orderId, format)` → abre URL em nova aba

10. **"Atualizar Status"** → `getTrackingStatus(orderId)` → refresh do status exibido

### 3.3 Validação ao Marcar como Enviado

**Arquivo:** `dashboard/src/pages/orders/OrderDetailModal.tsx`

No handler de "Marcar como Enviado" (`handleShipOrder`), adicionar verificação:

```typescript
const handleShipOrder = async () => {
  // Se não tem tracking code E não tem etiqueta Melhor Envio
  if (!order.trackingCode && !order.labelUrlMe) {
    // Abrir modal perguntando se deseja informar tracking code
    setShowTrackingPrompt(true);
    return; // Não marca como enviado ainda
  }
  // Se tem tracking ou label, prossegue normalmente
  await OrderService.ship(order.id);
  refreshOrderDetail();
};
```

**TrackingPrompt Modal:**
```
┌──────────────────────────────────┐
│ 📦 Marcar como Enviado           │
│                                  │
│ Deseja informar um código de     │
│ rastreio antes de marcar como    │
│ enviado? (opcional)              │
│                                  │
│ Código: [________________]       │
│                                  │
│ [Pular]  [Salvar e Enviar]       │
└──────────────────────────────────┘
```

- "Pular" → marca como SHIPPED sem tracking
- "Salvar e Enviar" → `updateShipping(id, { trackingCode })` → marca como SHIPPED

### 3.4 MelhorEnvioConfig.tsx — Exibição de Saldo

**Arquivo:** `dashboard/src/components/shipping/MelhorEnvioConfig.tsx`

Adicionar após o título da seção:

```tsx
{/* Saldo da Carteira */}
<div className="mt-4 p-3 bg-blue-50 rounded-lg border border-blue-100">
  <span className="text-[10px] uppercase font-black text-blue-400 tracking-widest">
    Saldo Melhor Envio
  </span>
  <div className="flex items-center justify-between mt-1">
    <span className="text-lg font-bold text-blue-800">
      {balance !== null 
        ? new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(balance)
        : '—'}
    </span>
    <button onClick={refreshBalance} className="text-xs text-blue-600 hover:text-blue-800">
      Atualizar
    </button>
  </div>
</div>
```

### 3.5 Testes

| Arquivo | Cenários |
|---|---|
| `OrderDetailModalDDT.test.tsx` (NOVO) | T01-T12: render com/sem tracking, gerar etiqueta, preview, print, cancel, saldo, tracking prompt |

### Árvore de Dependência — Fase 3

```
Fase 2 (endpoints backend)
  → OrderService.ts (novos métodos axios)
    → OrderDetailModal.tsx (seção gerenciar envio + tracking prompt)
    → MelhorEnvioConfig.tsx (exibição de saldo)
    → OrderDetailModalDDT.test.tsx (NOVO)
```

---

## Fase 4 — Store Exibição de Tracking e Label (Frontend)

### Objetivo
Garantir que a store exiba corretamente o tracking code (agora populado pela Fase 1) e opcionalmente o link da etiqueta.

### 4.1 OrderDetailPage.tsx — Ajustes

**Arquivo:** `store/src/pages/OrderDetailPage.tsx`

A seção de rastreio (linhas 379-386) já funciona. Melhorias:

```tsx
{/* Rastreio */}
{order.trackingCode && (
  <div className="bg-white rounded-md shadow-sm border border-gray-200 p-6">
    <h3 className="text-sm font-bold text-gray-800 mb-3 flex items-center gap-2">
      <Truck size={14} /> Rastreio
    </h3>
    <p className="text-sm text-gray-600 font-mono bg-gray-50 px-3 py-2 rounded">
      {order.trackingCode}
    </p>
    {order.shippingProvider?.toLowerCase().includes('correios') && (
      <a
        href={`https://link.mercadolivre.com.br/tracking/${order.trackingCode}`}
        target="_blank"
        rel="noopener noreferrer"
        className="mt-2 inline-flex items-center gap-1 text-xs text-indigo-600 hover:text-indigo-800"
      >
        <ExternalLink size={12} /> Rastrear nos Correios
      </a>
    )}
    {order.shippingProvider?.toLowerCase().includes('jadlog') && (
      <a
        href={`https://www.jadlog.com.br/tracking?trackingCode=${order.trackingCode}`}
        target="_blank"
        rel="noopener noreferrer"
        className="mt-2 inline-flex items-center gap-1 text-xs text-indigo-600 hover:text-indigo-800"
      >
        <ExternalLink size={12} /> Rastrear na Jadlog
      </a>
    )}
  </div>
)}
```

**Nota:** Nenhuma mudança estrutural. A store já busca o pedido completo via `GET /api/orders/{id}`, e o backend agora retorna `trackingCode` preenchido (Fase 1).

### 4.2 Testes

- `OrderDetailPage.test.tsx` — verificar que tracking code é renderizado quando presente
- Nenhum teste existente deve quebrar

### Árvore de Dependência — Fase 4

```
Fase 1 (tracking populado no backend)
  → OrderDetailPage.tsx (já renderiza, ajustes cosméticos)
```

---

## Árvore de Dependência Global

```
Fase 1 — Pipeline de etiqueta + tracking (backend)
  │
  ├──→ Fase 2 — Endpoints admin + saldo (backend)
  │      │
  │      └──→ Fase 3 — Dashboard UI (gerenciar envio)
  │
  └──→ Fase 4 — Store (tracking já funciona, ajustes cosméticos)
```

## Resumo de Arquivos por Fase

### Fase 1 (Backend — Core)

| Arquivo | Ação |
|---|---|
| `MelhorEnvioClient.java` | **Modificar** — adicionar `generate()`, `getOrderInfo()`, `getTracking()` |
| `ShippingGateway.java` | **Modificar** — adicionar `generateLabel()`, `fetchTrackingCode()` |
| `MelhorEnvioGatewayAdapter.java` | **Modificar** — implementar novos métodos |
| `ShippingAutomationService.java` | **Modificar** — novo pipeline (addToCart → checkout → generate → print → fetchTracking) |
| `ShippingAutomationServiceDDTTest.java` | **Modificar** — mock novos métodos |
| `MelhorEnvioGatewayAdapterDDTTest.java` | **Criar** — testes do adapter |

### Fase 2 (Backend — Admin)

| Arquivo | Ação |
|---|---|
| `MelhorEnvioAdminService.java` | **Criar** — orquestração de operações admin |
| `MelhorEnvioBalanceResponse.java` | **Criar** — DTO saldo |
| `MelhorEnvioLabelResponse.java` | **Criar** — DTO label |
| `MelhorEnvioCancelRequest.java` | **Criar** — DTO cancelamento |
| `AdminOrderShippingRequest.java` | **Criar** — DTO update shipping |
| `AdminOrderController.java` | **Modificar** — adicionar 8 novos endpoints |
| `OrderService.java` | **Modificar** — adicionar `updateOrderShipping()` |
| `MelhorEnvioClient.java` | **Modificar** — adicionar `getBalance()`, `printFile()`, `preview()`, `cancel()`, `cancellable()`, `search()` |
| Testes DDT (3 novos arquivos) | **Criar** |

### Fase 3 (Dashboard)

| Arquivo | Ação |
|---|---|
| `OrderService.ts` | **Modificar** — adicionar 9 novos métodos |
| `OrderDetailModal.tsx` | **Modificar** — adicionar seção "Gerenciar Envio" + tracking prompt |
| `MelhorEnvioConfig.tsx` | **Modificar** — exibir saldo da carteira |
| `OrderDetailModalDDT.test.tsx` | **Criar** — testes da nova seção |

### Fase 4 (Store)

| Arquivo | Ação |
|---|---|
| `OrderDetailPage.tsx` | **Modificar** — adicionar links de rastreio por transportadora |
| `OrderDetailPage.test.tsx` | **Modificar** — verificar renderização de tracking |


# [x] retorna modelo antigo da exibição de preço do produtoCard do projeto store

# [x] investigar o motivo de não esta deletando a variavel.

# [x] padronização no modal imformações pessoais consta 1 input NOME COMPLETO, na pagina de checkout tem 2 input nome e sobrenoma, isso faz o sobrenome sempre vim vazio pois não fica salvo na informação do perfil

# [x] corrigir a exibição dos templates dos email no projeto dashboad a exibição não esta mostrando com a formatação adequada.

# [x] na pagina blog versão mobile a seção CATEGORIAS deve fica acima dos cardBlog

==================

# [] correção futura polling do mercado para na verificação de parcela.

=====================


# auditoria

Relatório de Auditoria — Geração de Etiqueta e Frete (Melhor Envio)
🔴 Críticos
2. Múltiplos volumes não tratados para Correios/J&T/Loggi
Documentação oficial: "Correios, J&T e Loggi não aceitam múltiplos volumes em uma única requisição. ... realizar N chamadas separadas para a rota /api/v2/me/cart, cada uma contendo apenas 1 volume." O MelhorEnvioGatewayAdapter.prepareCartPayload() (MelhorEnvioGatewayAdapter.java:135-163) envia todos os volumes numa única chamada independentemente da transportadora. Pedidos com múltiplos itens via Correios/J&T/Loggi serão rejeitados pela API com erro 422.
3. agency ausente para Latam Cargo, Azul Cargo e Buslog
Documentação oficial: "O campo agency (ID da agência) é obrigatório para as transportadoras Latam Cargo, Azul Cargo e Buslog." O payload do carrinho em MelhorEnvioPayloadBuilder e MelhorEnvioDriver não inclui o campo agency. Se o serviço selecionado pertencer a uma dessas transportadoras, a chamada falhará.
4. economic_activity_code (CNAE) ausente
Documentação oficial: "economic_activity_code (CNAE - obrigatório para LATAM)" — ausente tanto no from quanto no to dos payloads de carrinho.
🟠 Altos
5. Dimensões mínimas inconsistentes entre buildVolumes e executeCreateShipment
- MelhorEnvioPayloadBuilder.buildVolumes(): altura mín. 2cm, largura mín. 11cm, comprimento mín. 16cm
- MelhorEnvioDriver.executeCreateShipment(): altura 16cm, largura 16cm, comprimento 16cm
Mesmo endpoint (/api/v2/me/cart), dois caminhos de código com limites diferentes. O caminho do ShippingAutomationService (via MelhorEnvioGatewayAdapter) permite altura de 2cm, que é fisicamente implausível para transporte.
6. country_id ausente no objeto from
buildToFromOrder() adiciona country_id: "BR", mas buildFrom() não inclui o campo. Embora o remetente seja sempre nacional, a omissão pode causar validação inconsistente.
7. options.reverse enviado em frete normal
MelhorEnvioPayloadBuilder.buildOptions() linha 161 define "reverse": false. O campo reverse é específico para logística reversa (endpoint /api/v2/me/cart/reverse). Enviá-lo em fretes normais é ruído no payload e pode causar comportamento inesperado.
8. Modo de impressão hardcoded como public
MelhorEnvioGatewayAdapter.java:77: Map.of("mode", "public", ...). Links de etiqueta públicos são acessíveis por qualquer pessoa com o link. Não há opção para modo private (requer login no Melhor Envio).
🟡 Médios
9. options.reverse com estrutura incorreta na logística reversa
MelhorEnvioDriver.executeCreateReverseLabel() linha 219: payload.put("options", List.of(Map.of("receipt", false, "own_hand", false, "reverse", true))). A documentação oficial para o endpoint de logística reversa (/api/v2/me/cart/reverse) mostra options como objeto (não array). Exemplo correto: "options": {"receipt": false, "own_hand": false, "reverse": true}.
10. Search sem filtro de status
MelhorEnvioClient.search() envia apenas ?q=query. A API suporta filtro adicional ?status=pending|released|posted|delivered|undelivered|suspended que poderia refinar buscas.
🟢 Observações / Baixos
11. Nome do User-Agent desatualizado — MelhorEnvioClient.java:22: "AtelieFilhosDeAruanda/1.0 (mundodearuanda@gmail.com)". O email de contato no .env é mundodearuanda@gmail.com mas o cadastro no Melhor Envio pode usar outro email — a documentação exige que o User-Agent contenha o nome da aplicação E um email de contato técnico válido.
12. Validação de customerStateRegister sem coleta no checkout — MelhorEnvioPayloadBuilder.buildToFromOrder() linha 65 lê order.getCustomerStateRegister(). É incerto se esse campo é coletado durante o checkout do cliente (pessoa física geralmente não tem Inscrição Estadual). O fallback para "ISENTO" mitiga, mas se o checkout enviar state_register vazio/null, o campo será preenchido como "ISENTO" mesmo para pessoas jurídicas que deveriam ter IE.

=====================

o item apois passar o prazo do pix ou ter o pagamento recusado/ou cancelado o estoque retorna?