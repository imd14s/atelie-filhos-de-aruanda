# Infinite Scroll na Loja (ShopPage + CategoryPage)

**Data de Criação:** 2026-07-15 19:24
**Agente:** OpenCode Claude

---

## Hierarquia de Verdade

BD → Testes Backend → Backend → Testes Frontend → Frontend

**Regras:**
- Nunca modificar testes sem autorização explícita
- Atualizar `docs/spec/storefront.md` ao final para refletir a paginação
- Backend **não precisa de modificações** — `ProductController.getAll()` já aceita `Pageable`

---

## Objetivo

Implementar infinite scroll (scroll infinito) nas páginas `ShopPage` (`/loja-de-artigos-religiosos`) e `CategoryPage` (`/categoria/:slug`) da loja, substituindo o carregamento único de todos os produtos por carregamento paginado com 20 itens por página.

---

## Estado Atual (Análise do Código)

### `store/src/services/productService.ts`

- `ProductFilters` (linha 103-109): sem `page` nem `size`
- `getProducts()` (linha 115-134):
  - Retorna `Promise<Product[]>` — array plano
  - Linha 128: `response.data?.content || (Array.isArray(response.data) ? response.data : [])` — trata tanto `Page` (Spring) quanto array direto
  - **Nunca envia `page`/`size`** como query params

### `store/src/pages/ShopPage.tsx`

- Estados: `products: Product[]`, `loading: boolean`
- `useEffect` (linha 22-63): busca **todos** os produtos de uma vez
- Linha 49-52: chamada direta `getProducts({ categoryId, sort })` sem paginação
- Linha 54: `flattenProducts(prodData)` — achatamento de variantes em itens individuais

### `store/src/pages/CategoryPage.tsx`

- Mesmo padrão do ShopPage
- Estados: `products: Product[]`, `loading: boolean`
- Linha 32: `getProducts({ category: currentCollection.id })` — sem paginação
- Linha 33: `flattenProducts(allProducts)`

### `store/src/pages/ShopPage.test.tsx`

- Mock `getProducts` (linha 69-75) retorna array plano de `Product[]`
- Testes verificam renderização de produtos por categoria

### Padrão Existente de Paginação

- `blog.service.ts` (linha 62-68): `PaginatedResponse<T>` com `content`, `totalElements`, `totalPages`, `size`, `number`
- `blog.service.ts` (linha 96-113): `getPosts()` envia `page`/`size` como query params, retorna `PaginatedResponse<BlogPost>`
- Dashboard `ProductsPage.tsx` (linha 75-111): infinite scroll via `scrollHeight - scrollTop <= clientHeight + 50`, estados `isFetchingNextPage`/`hasMore`/`page`, append de `[...prev, ...data.content]`

---

## Especificação Técnica

### 1. Modificar `store/src/services/productService.ts`

#### 1.1 Adicionar `PaginatedResponse<T>` (interface exportada)

Reaproveitar o mesmo formato do `blog.service.ts`:

```typescript
export interface PaginatedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}
```

#### 1.2 Estender `ProductFilters`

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

#### 1.3 Modificar `getProducts()`

**Tipo de retorno:** mudar de `Promise<Product[]>` para `Promise<PaginatedResponse<Product>>`

**Alterações:**
1. Enviar `page` e `size` como query params quando presentes
2. Linha 128: ajustar extração de dados — a resposta do Spring já é `PaginatedResponse`, então retornar `response.data` diretamente (em vez de extrair `.content`)
3. Manter normalização dos produtos dentro do `content`

```typescript
getProducts: async (filters: ProductFilters = {}): Promise<PaginatedResponse<Product>> => {
  try {
    const params = new URLSearchParams();
    if (filters.categoryId) params.append('categoryId', filters.categoryId);
    if (filters.category) params.append('categoryId', filters.category);
    if (filters.sort) params.append('sort', filters.sort);
    if (filters.search) params.append('q', filters.search);
    if (filters.page !== undefined) params.append('page', String(filters.page));
    if (filters.size !== undefined) params.append('size', String(filters.size));

    const response = await api.get('/products', {
      params,
      headers: TENANT_HEADER
    });

    const rawData = response.data as PaginatedResponse<RawProduct>;
    return {
      ...rawData,
      content: rawData.content?.map((rawProductItem: RawProduct) => normalizeProduct(rawProductItem)) ?? []
    };
  } catch (error) {
    console.error("[productService] Error fetching products:", error);
    throw error;
  }
}
```

**⚠️ Breaking change:** consumidores atuais que usam `getProducts()` e esperam `Product[]` precisam ser atualizados para `response.content`.

### 2. Modificar `store/src/pages/ShopPage.tsx`

#### 2.1 Estados

| Estado | Tipo | Padrão | Descrição |
|--------|------|--------|-----------|
| `allProducts` | `Product[]` | `[]` | Acumula todos os produtos carregados |
| `page` | `number` | `0` | Página atual |
| `hasMore` | `boolean` | `true` | Se há mais páginas |
| `isInitialLoading` | `boolean` | `true` | Loading da primeira carga |
| `isLoadingMore` | `boolean` | `false` | Loading de páginas seguintes |

#### 2.2 Fluxo de Carga Inicial

No `useEffect` atual (linhas 22-63):

1. **Reseta** ao mudar `categoryFilter`/`sortFilter`: `setPage(0)`, `setAllProducts([])`, `setHasMore(true)`, `setIsInitialLoading(true)`
2. **Chama** `getProducts({ page: 0, size: 20, categoryId: resolvedCategoryId, sort: mappedSort })`
3. **Atualiza** `allProducts` com `response.content`, `hasMore` com `page + 1 < totalPages`
4. **Aplica** `flattenProducts` nos `response.content` antes de setar

#### 2.3 Função `loadMore`

```typescript
const loadMore = async () => {
  if (isLoadingMore || !hasMore) return;
  setIsLoadingMore(true);
  const nextPage = page + 1;
  try {
    const response = await productService.getProducts({
      categoryId: resolvedCategoryId,
      sort: mappedSort,
      page: nextPage,
      size: 20,
    });
    setAllProducts(prev => [...prev, ...flattenProducts(response.content)]);
    setHasMore(nextPage + 1 < response.totalPages);
    setPage(nextPage);
  } catch (error) {
    console.error('Error loading more products:', error);
  } finally {
    setIsLoadingMore(false);
  }
};
```

#### 2.4 Scroll Handler

Mesmo padrão do dashboard (`ProductsPage.tsx:104-111`):

```typescript
const handleScroll = (event: React.UIEvent<HTMLDivElement>) => {
  const { scrollTop, clientHeight, scrollHeight } = event.currentTarget;
  if (scrollHeight - scrollTop <= clientHeight + 50) {
    if (!isLoadingMore && !isInitialLoading && hasMore) {
      loadMore();
    }
  }
};
```

#### 2.5 Renderização

- Grid: usar `allProducts` em vez de `products` (que é removido)
- Após o grid: adicionar sentinela com spinner quando `isLoadingMore`
- Quando `hasMore === false`: não exibir spinner
- `isInitialLoading`: mesmo spinner centralizado atual

```tsx
{/* Grid de produtos */}
{allProducts.length > 0 ? (
  <div data-testid="product-grid" className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
    {allProducts.map(product => (
      <ProductCard key={`${product.id}-${product.parentVariantId || 'base'}`} product={product} />
    ))}
  </div>
) : !isInitialLoading ? (
  <EmptyState ... />
) : null}

{/* Sentinela para infinite scroll */}
{isLoadingMore && (
  <div className="flex justify-center py-8">
    <Loader2 className="animate-spin text-[var(--dourado-suave)]" size={24} />
  </div>
)}
```

### 3. Modificar `store/src/pages/CategoryPage.tsx`

Mesma lógica do ShopPage:

- Substituir `products`/`loading` por `allProducts`/`page`/`hasMore`/`isInitialLoading`/`isLoadingMore`
- Carga inicial com `page=0, size=20`
- Scroll handler idêntico
- `loadMore` idêntico
- Spinner sentinela após grid

### 4. Modificar `store/src/pages/ShopPage.test.tsx`

#### 4.1 Ajustar Mock

O mock atual (linha 69-75) retorna `Product[]` diretamente. Deve retornar `PaginatedResponse<Product>`:

```typescript
mockGetProducts.mockImplementation((filters: Record<string, unknown> = {}) => {
  const { categoryId } = filters;
  const filtered = categoryId
    ? ALL_PRODUCTS.filter(product => product.categoryId === categoryId)
    : ALL_PRODUCTS;
  return Promise.resolve({
    content: filtered,
    totalElements: filtered.length,
    totalPages: 1,
    size: 20,
    number: 0,
  });
});
```

#### 4.2 Ajustar Verificações

- Testes que verificam `mockGetProducts` com `{ categoryId: ... }` continuam válidos (o filtro está nos params enviados)
- Como o mock sempre retorna `totalPages: 1`, o infinite scroll não tentará carregar mais páginas

### 5. Ajustar `flattenProducts` (se necessário)

Atualmente recebe `Product[]` e retorna `Product[]`. Com paginação, cada lote já vem do backend com `content` normalizado. `flattenProducts` deve continuar funcionando — é chamado em cada lote individualmente antes do append.

---

## Árvore de Dependência

```
productService.ts (PaginatedResponse + page/size nos params + retorno PaginatedResponse)
  → ShopPage.tsx (infinite scroll com scroll event + append de páginas)
  → CategoryPage.tsx (mesma lógica do ShopPage)
  → ShopPage.test.tsx (ajuste de mock para PaginatedResponse)
```

---

## Critérios de Aceitação

1. `getProducts()` retorna `PaginatedResponse<Product>` em vez de `Product[]`
2. `ProductFilters` aceita `page` e `size`
3. ShopPage carrega apenas 20 produtos inicialmente
4. ShopPage carrega mais 20 produtos ao scrollar até o fim
5. `isLoadingMore` exibe spinner ao final do grid
6. `hasMore === false` não exibe spinner
7. Ao mudar filtro/sort, reseta para página 0
8. CategoryPage segue mesmo comportamento
9. Testes existentes do ShopPage continuam passando
10. `flattenProducts` funciona corretamente com lotes paginados (sem quebra)

---

## Opções de Abordagem

### Abordagem Recomendada: Modificar `getProducts()` para retornar `PaginatedResponse<Product>`

**Justificativa:**
- Alinha com o contrato real do backend (Spring `Page`)
- Consistente com `blog.service.ts:getPosts()` que já usa `PaginatedResponse<BlogPost>`
- Menos código duplicado (vs. criar método separado)
- Breaking change controlado: apenas 2 consumidores (ShopPage, CategoryPage)

### Abordagem Alternativa 1: Método separado `getProductsPaginated()`

Manter `getProducts()` intacto e criar `getProductsPaginated()` que retorna `PaginatedResponse`.
- **Prós:** Sem breaking change, compatibilidade retroativa
- **Contras:** Duplicação de lógica de params/normalização, código mais poluído

### Abordagem Alternativa 2: IntersectionObserver em vez de Scroll Event

Usar `IntersectionObserver` API em um elemento sentinela em vez de scroll event.
- **Prós:** Mais performático (não dispara a cada pixel), não precisa de throttle manual
- **Contras:** Inconsistente com o padrão do dashboard (que usa scroll event), requer refatoração adicional
- **Recomendação:** Usar scroll event por consistência com o dashboard; migrar para IntersectionObserver pode ser uma tarefa separada no futuro

---

## Referências no Código

| Referência | Arquivo | Linhas |
|------------|---------|--------|
| PaginatedResponse existente | `store/src/services/blog.service.ts` | 62-68 |
| Paginação com page/size | `store/src/services/blog.service.ts` | 96-113 |
| Infinite scroll (dashboard) | `dashboard/src/pages/products/ProductsPage.tsx` | 75-111 |
| ProductFilters atual | `store/src/services/productService.ts` | 103-109 |
| getProducts atual | `store/src/services/productService.ts` | 115-134 |
| ShopPage fetch atual | `store/src/pages/ShopPage.tsx` | 22-63 |
| CategoryPage fetch atual | `store/src/pages/CategoryPage.tsx` | 19-44 |
| Testes ShopPage | `store/src/pages/ShopPage.test.tsx` | 28-76 |
| flattenProducts | `store/src/utils/productUtils.ts` | 102-148 |

---

## Status da Tarefa

**Status:** ⏳ AGUARDANDO REVISÃO
**Checkpoint:** Revisão da task
