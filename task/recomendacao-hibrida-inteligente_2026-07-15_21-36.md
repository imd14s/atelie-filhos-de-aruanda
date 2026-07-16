# Recomendação Híbrida Inteligente na Página do Produto

**Data de Criação:** 2026-07-15 21:36
**Agente:** OpenCode Claude

---

## Hierarquia de Verdade

BD → Testes Backend → Backend → Testes Frontend → Frontend

**Regras:**
- Nunca modificar testes sem autorização explícita
- Atualizar `docs/spec/catalog.md` ao final para refletir o novo motor de recomendação
- **Nenhuma alteração no backend** — todos os endpoints utilizados já existem

---

## Objetivo

Substituir o sistema de recomendações atual da `ProductPage.tsx` (que busca apenas produtos da **mesma categoria** com limite de **4** em grid estático) por um **motor de recomendação híbrido frontend-only** que combina múltiplas fontes com pontuação de relevância, exibindo **até 21 produtos** em um **carrossel horizontal com navegação por setas**.

---

## Estado Atual (Análise do Código)

### `store/src/pages/ProductPage.tsx`

- **Linhas 144-161:** Bloco de recomendações dentro do `useEffect` principal:
  - Usa `productService.getProducts({ categoryId: data.categoryId })` — **apenas mesma categoria**
  - Filtra o produto atual com `filter(recommendation => recommendation.id !== data.id)`
  - Aplica `toRecommendationCard()` para mapear variante de capa
  - Limita a `recs.slice(0, 4)` — **máximo 4 produtos**
- **Linhas 1087-1106:** Renderização em **grid estático** (`grid-cols-2 md:grid-cols-4 gap-6`) com `ProductCard`
- **Estados atuais:** `recommendations: Product[]`, `loadingRecs: boolean`
- **currentVariant:** já existe (linhas 68-78, 131-142) — usado na seleção de variante, mas **não** nas recomendações

### `store/src/components/FeaturedCarousel.tsx`

- Carrossel funcional com sistema de **clones + `translate3d` + `transition` 450ms `ease`**
- `itemsForWidth(width)`: **4** (≥1024px), **2** (≥640px), **1** (<640px)
- Loop infinito com `wrapIndex`: adiciona clones no início/fim
- Botões `ChevronLeft` / `ChevronRight` com `aria-label`
- **Usa `ProductCard`** internamente
- **Prop:** `{ products: Product[] }`
- Se `products.length <= itemsPerView`, não faz loop (centraliza)

### `store/src/components/FeaturedCarousel.utils.ts`

- `itemsForWidth(width: number): number` — retorna 4, 2 ou 1
- `wrapIndex(index: number, length: number, itemsPerView: number): number` — wrap para loop infinito

### `store/src/services/productService.ts`

- `ProductFilters` já tem `page?`, `size?` (adicionado pelo infinite scroll)
- `getProducts()` já retorna `PaginatedResponse<Product>` com `{ content, totalElements, totalPages, size, number }`
- `getProductBySlug()` — disponível

### `store/src/services/orderService.ts`

- `history.get()` — retorna `Promise<Product[]>` via `GET /history/my`
- Extrai `historyItem.product` de cada item do histórico
- `history.add()`, `history.clear()` — disponíveis

### `store/src/utils/productUtils.ts`

- `toRecommendationCard(product: Product): Product` — mapeia variante de capa (name, slug, parentVariantId)
- Usa `pickCoverVariant()` para encontrar a variante principal

### `store/src/types/product.ts`

- Interface `Product` completa com: `id`, `name`, `slug`, `categoryId`, `variants`, `averageRating`, `totalReviews`
- Interface `Variant` com: `id`, `slug`, `name`, `color`, `size`, `isMain`, `images`

### `store/src/utils/recommendationEngine.ts`

- **NÃO EXISTE** — será criado

---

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

export async function fetchRecommendations(
  input: RecommendationInput,
  maxResults: number = 21
): Promise<Product[]>
```

**Fontes de dados (coletadas em paralelo via `Promise.allSettled` para resiliência):**

| Fonte | Endpoint | Condição | Peso base |
|-------|----------|----------|-----------|
| **A — Mesma categoria** | `GET /api/products?categoryId=X&size=50` | `categoryId != null` | `+10` |
| **B — Histórico do usuário** | `GET /history/my` → extrair `categoryId` distintos → `GET /api/products?categoryId=Y&size=20` (por categoria) | `userId != null` | `+6` |

**Algoritmo de pontuação (por candidato):**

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

**Fluxo completo de `fetchRecommendations()`:**

1. Se `categoryId` existe → `getProducts({ categoryId, size: 50 })` → candidatesA
2. Se `userId` existe → `orderService.history.get()` → extrair `categoryId` dos produtos visitados (distintos) → para cada categoria distinta → `getProducts({ categoryId, size: 20 })` → candidatesB (paralelo via `Promise.allSettled`)
3. Mesclar `[...candidatesA, ...candidatesB]`
4. Deduplicar por `product.id` (manter a primeira ocorrência = maior prioridade)
5. Excluir o produto atual (`productId`)
6. Para cada candidato, calcular `relevanceScore` (usando `calculateScore`)
7. Ordenar por `relevanceScore` decrescente
8. Pegar os top `maxResults` (21)
9. Aplicar `toRecommendationCard()` para cada um (usar a função existente de `productUtils.ts`)
10. Retornar `Product[]` ordenado

**Edge cases:**
- `categoryId == null`: pular fonte A, usar só histórico
- `userId == null`: pular fonte B, usar só mesma categoria
- Histórico vazio: pular fonte B
- Falha em uma fonte (ex: network error em A): continuar com a outra (Promise.allSettled)
- Nenhum candidato encontrado: retornar array vazio

**Observação:** Usar `Promise.allSettled` em vez de `Promise.all` para garantir resiliência — se uma fonte falhar, as outras continuam.

### 2. Criar `store/src/components/RecommendationCarousel.tsx`

Carrossel horizontal baseado no padrão `FeaturedCarousel` já existente.

**Comportamento:**
- Usa a mesma arquitetura de **clones + `translate3d` + `transition` 450ms `ease`**
- Itens por viewport (via `itemsForWidth` do `FeaturedCarousel.utils.ts`): **4** (≥ 1024px), **2** (≥ 640px), **1** (< 640px)
  - *Nota:* A spec original pedia 5/3/2, mas para manter consistência com o `FeaturedCarousel` existente e reutilizar `itemsForWidth`, adotamos 4/2/1. Isso evita criar lógica de breakpoint duplicada.
- Setas `ChevronLeft` / `ChevronRight` com estilo idêntico ao `FeaturedCarousel`
- Transição de 450ms com `ease`
- Loop infinito apenas quando `products.length > itemsPerView`; caso contrário, exibe centralizado sem setas
- Se `products.length === 0`, retorna `null`
- Acessibilidade: `aria-label` nos botões
- Reutiliza `ProductCard` para cada slide
- Usa `no-scrollbar` CSS class

**Props:**
```typescript
interface RecommendationCarouselProps {
  products: Product[];
}
```

### 3. Modificar `store/src/pages/ProductPage.tsx`

| Atual | Novo |
|-------|------|
| `getProducts({ categoryId })` | `fetchRecommendations({ productId, categoryId, currentVariant, userId })` |
| `recs.slice(0, 4)` | Engine já retorna top 21 |
| Grid estático (`grid-cols-2 md:grid-cols-4 gap-6`) | `<RecommendationCarousel products={recommendations} />` |

**Substituir bloco de busca (atuais linhas 144-161) por:**
```typescript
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

**Substituir bloco de renderização (atuais linhas 1087-1106) por:**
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

**Estado `recommendations`:** permanece como `Product[]` (sem limite fixo). O engine já retorna no máximo 21.

### 4. Testes

#### `store/src/utils/__tests__/recommendationEngine.test.ts`

Localização: seguir padrão do projeto (`__tests__` no mesmo diretório).

**Cenários a testar:**
1. **Mesma categoria**: 10 produtos da mesma categoria → todos recebem `+10`, retorna top 21
2. **Com histórico**: mock `orderService.history.get()` → produtos visitados de 2 categorias → engine adiciona `+6` para essas categorias
3. **Com atributos similares**: variante atual tem `color: 'azul'` → candidato com `color: 'azul'` recebe `+5`
4. **Deduplicação**: mesmo produto aparece na fonte A e B → mantido apenas uma vez
5. **Exclusão do produto atual**: produto visitado não aparece nas recomendações
6. **Sem categoryId e sem userId**: retorna array vazio
7. **Fallback com variante ausente**: produto sem variantes → engine não quebra, `toRecommendationCard` devolve inalterado
8. **Score sorting**: produtos com maior score vêm primeiro
9. **Resiliência (Promise.allSettled)**: fonte A falha (rejeita) → continua com fonte B

#### `store/src/components/__tests__/RecommendationCarousel.test.tsx`

Baseado em `FeaturedCarousel.test.tsx`:
1. Renderiza carrossel com N produtos (N > itemsPerView)
2. Navegação com setas esquerda/direita
3. Loop infinito (volta ao início após o último)
4. `products.length === 0` → retorna `null`
5. `products.length <= itemsPerView` → não exibe setas

#### Regressão em `ProductPage`

Nenhum ajuste necessário nos testes existentes — o engine substitui a chamada direta ao `productService`, mas os mocks existentes continuam válidos. Se houver mock de `productService.getProducts` nos testes da ProductPage, eles precisarão ser ajustados para mockar `fetchRecommendations` + `orderService.history.get`.

---

## Arquivos a criar/modificar

| Arquivo | Ação | Finalidade |
|---------|------|------------|
| `store/src/utils/recommendationEngine.ts` | **Criar** | Motor de recomendação híbrido (coleta + scoring) |
| `store/src/utils/__tests__/recommendationEngine.test.ts` | **Criar** | Testes unitários do engine |
| `store/src/components/RecommendationCarousel.tsx` | **Criar** | Carrossel horizontal com setas (baseado em FeaturedCarousel) |
| `store/src/components/__tests__/RecommendationCarousel.test.tsx` | **Criar** | Testes do carrossel |
| `store/src/pages/ProductPage.tsx` | **Modificar** | Usar engine + carrossel no lugar do grid estático |
| `docs/spec/catalog.md` | **Modificar** | Atualizar spec com novo sistema de recomendações |

---

## Riscos e Dependências

- **Infinite Scroll na ShopPage/CategoryPage:** O `productService.getProducts()` **já foi atualizado** com `page`/`size` e `PaginatedResponse` pela tarefa anterior. Confirmar que isso está em `dev` antes de iniciar.
- **FeaturedCarousel:** Já existe e funcional. RecommendationCarousel deve reutilizar `itemsForWidth` e `wrapIndex` do utils compartilhado.
- **`currentVariant` na ProductPage:** Já existe e é atualizado via `applyVariantSelection`. O engine recebe `currentVariant` opcional — se `undefined`, os bônus de cor/tamanho simplesmente não são aplicados.
- **Nenhuma dependência de backend:** Todos os endpoints (`GET /products`, `GET /history/my`) já existem.

---

## Árvore de dependência

```
recommendationEngine.ts (coleta + scoring)
  ├── productService.getProducts() — endpoint existente
  └── orderService.history.get() — endpoint existente
        └── usado por: ProductPage.tsx (fetchRecommendations no useEffect)
              └── RecommendationCarousel.tsx (renderização dos top 21)
                    └── FeaturedCarousel.utils.ts (itemsForWidth, wrapIndex)
                    └── ProductCard.tsx (cada slide)
```
