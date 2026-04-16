# 🔍 Investigação Completa: Implementação do Frontend - Catálogo de Produtos

## Data: 15/04/2026
## Status: Frontend Incompleto - Múltiplas Correções Necessárias

---

## 1. Visão Geral

### 1.1 Objetivo
Identificar **o que falta implementar** no frontend para que os 34 testes da seção "Catálogo de Produtos" passem.

### 1.2 Metodologia
- Análise comparativa entre testes e implementação
- Revisão linha-por-linha dos componentes críticos
- Verificação de seletores CSS e acessibilidade
- Validação de integração com backend

### 1.3 Status Atual
- ✅ **Backend**: Implementado e funcional (porém não respondendo na porta correta)
- ❌ **Frontend**: Múltiplas correções necessárias
- ❌ **Testes E2E**: 34 falhando (75.6% taxa de falha)

---

## 2. Problemas Críticos Identificados

### 2.1 Hero.tsx - Botões CTA sem Role (ALTA PRIORIDADE)

**Problema**: Teste espera `getByRole('button')` mas encontra `<Link>` sem role

**Código Atual** (`Hero.tsx:33-44`):
```tsx
<Link to="/store" className="...">
  Ver Coleção
</Link>
<Link to="/about" className="...">
  Nossa História
</Link>
```

**Problema**: Links não têm `role="button"` e teste falha

**Solução**:
```tsx
<Link 
  to="/store" 
  role="button"
  aria-label="Ver coleção completa"
  className="..."
>
  Ver Coleção
</Link>
```

**Testes Afetados**:
- `[Home][CF] Hero section renders correctly with CTA`
- `[Home][CF] Navigation to categories works`

---

### 2.2 ShopPage - Falta UI de Ordenação (ALTA PRIORIDADE)

**Problema**: Teste tenta usar `getByRole('combobox')` para ordenação, mas componente não existe

**Código Atual** (`ShopPage.tsx`):
- Apenas usa `searchParams` da URL
- Não tem UI visível para ordenação
- Sort é feito via query param `sort=newest`

**Solução**: Adicionar seletor visível
```tsx
<select 
  data-testid="sort-select"
  value={sortFilter}
  onChange={(e) => {
    const params = new URLSearchParams(searchParams);
    params.set('sort', e.target.value);
    setSearchParams(params);
  }}
  className="..."
>
  <option value="newest">Mais recentes</option>
  <option value="price,asc">Menor preço</option>
  <option value="price,desc">Maior preço</option>
</select>
```

**Testes Afetados**:
- `[Shop][CF] Sort by lowest price`
- `[Shop][CF] Sort by highest price`
- `[Shop][CF] Sort by newest`

---

### 2.3 ProductCard - Falta data-testid (MÉDIA PRIORIDADE)

**Problema**: Componente não tem `data-testid` estáveis para testes

**Código Atual**: Nenhuma `data-testid` encontrada

**Solução**: Adicionar data-testid
```tsx
<div data-testid="product-card" className="...">
  <img data-testid="product-image" ... />
  <h3 data-testid="product-name">{product.name}</h3>
  <span data-testid="product-price">{priceFormatted}</span>
  <button data-testid="add-to-cart">Comprar</button>
</div>
```

**Testes Afetados**: Múltiplos testes de listagem

---

### 2.4 ShopPage - Produtos não renderizam (CRÍTICO)

**Problema**: Teste espera encontrar produtos mas grid está vazio

**Causas Prováveis**:
1. ❌ **Backend não tem produtos** - API retorna lista vazia
2. ❌ **API URL incorreta** - Frontend aponta para `:8000`, backend em `:8080`
3. ❌ **ProductCard quebra** - Erro de renderização silenciosa

**Evidências**:
- `.env` mostra: `VITE_API_URL=http://localhost:8000`
- Backend roda em `:8080` (confirmado via `ps aux`)
- curl em `:8000/api/categories` não responde
- curl em `:8080/api/categories` não testado diretamente

**Solução**:
1. Verificar se backend está rodando em `:8000` ou `:8080`
2. Corrigir `.env` se necessário
3. Popular banco com dados de teste

**Testes Afetados**:
- `[Shop][CF] Product listing displays correctly` (e 10+ outros)

---

### 2.5 CategoryPage - Breadcrumb não visível (MÉDIA PRIORIDADE)

**Problema**: Teste espera breadcrumb mas componente não está sendo usado

**Código Atual** (`CategoryPage.tsx`):
- Breadcrumbs component existe: `src/components/Breadcrumbs.tsx`
- CategoryPage NÃO usa Breadcrumbs
- Tem link "Todos os Produtos" mas não é breadcrumb estruturado

**Solução**: Adicionar Breadcrumbs
```tsx
import Breadcrumbs from '../components/Breadcrumbs';

<CategoryPage>
  <Breadcrumbs />
  <header>...</header>
</CategoryPage>
```

**Testes Afetados**:
- `[Category][CF] Breadcrumb navigation works`

---

### 2.6 ProductPage - Múltiplas Funcionalidades (ALTA PRIORIDADE)

**Problema**: 16 testes falhando na ProductPage

**Funcionalidades Afetadas**:
1. ❌ Galeria de imagens (lightbox não implementado)
2. ❌ Vídeo media (não testado se suporta)
3. ❌ Variantes (pode não ter produtos com variantes)
4. ❌ Preço PIX (não implementado)
5. ❌ Parcelamento (implementado mas pode falhar)
6. ❌ Estoque (mensagem não aparece)
7. ❌ Reviews (seção pode não existir)

**Soluções Necessárias**:
- Implementar Lightbox component
- Adicionar suporte a vídeo
- Implementar preço PIX
- Adicionar mensagens de estoque
- Implementar Reviews section

---

### 2.7 SearchPage - Funciona mas depende de dados (MÉDIA)

**Status**: ✅ Implementado corretamente

**Problema**: Testes falham porque não há produtos na busca

**Solução**: Popular banco com dados de teste

---

## 3. Análise de Backend

### 3.1 Endpoints Disponíveis

**ProductController** (`/api/products`):
- ✅ `GET /` - Lista produtos (com filtros)
- ✅ `GET /{id}` - Busca por ID
- ✅ `POST /` - Cria produto
- ✅ `PUT /{id}` - Atualiza
- ✅ `DELETE /{id}` - Remove

**CategoryController** (`/api/categories`):
- ✅ `GET /` - Lista categorias
- ✅ `GET /{id}` - Busca por ID
- ✅ `POST /` - Cria categoria
- ✅ `PUT /{id}` - Atualiza
- ✅ `DELETE /{id}` - Remove

### 3.2 Problema de Conectividade

**Problema Crítico**: Backend pode não estar acessível

**Evidências**:
- Backend log mostra: `Started EcommerceApplication in 19.012 seconds`
- Backend roda na porta `:8080` (padrão Spring Boot)
- Frontend `.env`: `VITE_API_URL=http://localhost:8000`
- curl em `:8000` não responde
- curl em `:8080` não testado

**Ação Necessária**:
```bash
# Testar backend diretamente
curl http://localhost:8080/api/categories
curl http://localhost:8080/api/products?size=5

# Se funcionar em 8080, corrigir .env:
# VITE_API_URL=http://localhost:8080
```

---

## 4. Lista Completa de Implementações Faltantes

### 4.1 Alta Prioridade (Crítico para testes)

| # | Componente | Problema | Testes Afetados | Tempo Est. |
|---|------------|----------|-----------------|------------|
| 1 | **Hero.tsx** | Links sem `role="button"` | 3 | 5 min |
| 2 | **ShopPage** | Falta UI de ordenação | 3 | 30 min |
| 3 | **ProductCard** | Sem data-testid | 10+ | 30 min |
| 4 | **Backend** | Conectividade/API | 30+ | 10 min |
| 5 | **Dados** | Banco vazio | 30+ | 15 min |

### 4.2 Média Prioridade

| # | Componente | Problema | Testes Afetados | Tempo Est. |
|---|------------|----------|-----------------|------------|
| 6 | **ProductPage** | Galeria/Lightbox | 3 | 60 min |
| 7 | **ProductPage** | Preço PIX | 2 | 30 min |
| 8 | **ProductPage** | Reviews section | 2 | 45 min |
| 9 | **CategoryPage** | Breadcrumb | 1 | 10 min |
| 10 | **ProductPage** | Mensagens estoque | 3 | 20 min |

### 4.3 Baixa Prioridade

| # | Componente | Problema | Testes Afetados | Tempo Est. |
|---|------------|----------|-----------------|------------|
| 11 | **ProductPage** | Vídeo media | 1 | 30 min |
| 12 | **ProductPage** | XSS protection | 1 | 15 min |
| 13 | **SearchPage** | Casos especiais | 2 | 15 min |

---

## 5. Plano de Ação

### Fase 1: Crítico (1-2 horas)

1. **Corrigir Hero.tsx** (5 min)
   ```tsx
   <Link to="/store" role="button" aria-label="Ver coleção">
   ```

2. **Corrigir ShopPage - UI de Sort** (30 min)
   ```tsx
   <select data-testid="sort-select">
   ```

3. **Adicionar data-testid no ProductCard** (30 min)
   ```tsx
   <div data-testid="product-card">
   ```

4. **Verificar Backend** (10 min)
   ```bash
   curl http://localhost:8080/api/categories
   # Se funcionar, atualizar .env
   ```

5. **Popular dados de teste** (15 min)
   - Criar 3-5 produtos via API
   - Criar categorias

### Fase 2: Funcionalidades (3-4 horas)

6. **ProductPage - Lightbox** (60 min)
7. **ProductPage - Preço PIX** (30 min)
8. **ProductPage - Reviews** (45 min)
9. **CategoryPage - Breadcrumb** (10 min)
10. **ProductPage - Estoque** (20 min)

### Fase 3: Acabamento (1-2 horas)

11. **ProductPage - Vídeo** (30 min)
12. **Security tests** (30 min)
13. **Search improvements** (15 min)

---

## 6. Código das Correções

### 6.1 Hero.tsx - Correção Completa

```tsx
// Adicionar role="button" e aria-label
<Link
  to="/store"
  role="button"
  aria-label="Ver coleção completa de produtos"
  className="w-full sm:w-auto bg-[var(--azul-profundo)] text-[var(--branco-off-white)] px-10 py-4 font-lato text-[11px] uppercase tracking-[0.2em] hover:bg-[var(--dourado-suave)] transition-all duration-500 shadow-xl flex items-center justify-center gap-2 group"
>
  Ver Coleção
  <ChevronRight size={16} className="group-hover:translate-x-1 transition-transform" />
</Link>
```

### 6.2 ShopPage - UI de Ordenação

```tsx
// Adicionar após o FilterSidebar
<div className="flex justify-between items-center mb-6">
  {/* Mobile filter button */}
  <button onClick={() => setIsFilterOpen(true)} className="lg:hidden">
    Filtros
  </button>

  {/* Sort Select */}
  <div className="ml-auto">
    <label htmlFor="sort-select" className="sr-only">
      Ordenar por
    </label>
    <select
      id="sort-select"
      data-testid="sort-select"
      value={sortFilter}
      onChange={(e) => {
        const params = new URLSearchParams(searchParams);
        params.set('sort', e.target.value);
        setSearchParams(params);
      }}
      className="w-full bg-transparent border-b border-[#0f2A44]/10 py-2 font-lato text-xs uppercase tracking-widest focus:outline-none focus:border-[#C9A24D]"
    >
      <option value="newest">Mais recentes</option>
      <option value="price,asc">Menor preço</option>
      <option value="price,desc">Maior preço</option>
    </select>
  </div>
</div>
```

### 6.3 ProductCard - data-testid

```tsx
<div
  data-testid="product-card"
  onClick={handleContainerClick}
  className="group relative flex flex-col bg-white overflow-hidden shadow-sm hover:shadow-md transition-all duration-300 rounded-sm border border-gray-100 max-w-[280px] mx-auto w-full cursor-pointer"
>
  <div className="relative aspect-square overflow-hidden bg-[var(--branco-off-white)] group-hover:opacity-95 transition-opacity">
    <img
      data-testid="product-image"
      src={imageUrl}
      alt={product.title || product.name || 'Produto'}
      // ... resto das props
    />
  </div>

  <div className="p-4 flex flex-col flex-1">
    <span data-testid="product-brand" className="font-lato text-[9px] font-bold uppercase tracking-[0.2em] text-[var(--dourado-suave)] mb-3 text-center block">
      Ateliê Aruanda
    </span>

    <div className="mb-1 block">
      <h3
        data-testid="product-name"
        className="font-playfair text-base text-[var(--azul-profundo)] line-clamp-1 h-6 leading-6 text-center group-hover:text-[var(--dourado-suave)] transition-colors duration-300"
        title={product.name || ''}
      >
        {product.name || 'Produto'}
      </h3>
    </div>

    <div className="mt-auto">
      <div className="flex flex-col mb-4">
        {hasDiscount && (
          <span data-testid="original-price" className="text-xs text-gray-400 line-through font-lato mb-0.5">
            {originalPriceFormatted}
          </span>
        )}
        <div className="flex items-center gap-3">
          <span data-testid="product-price" className="font-lato text-xl font-black text-[var(--azul-profundo)]">
            {priceFormatted}
          </span>
          {hasDiscount && (
            <span data-testid="discount-badge" className="text-[var(--verde-musgo)] font-lato text-xs font-bold tracking-tight">
              {discountPercentage}% OFF
            </span>
          )}
        </div>
      </div>

      <Button
        data-testid="add-to-cart"
        onClick={handleAddToCart}
        isLoading={loading}
        disabled={isOutOfStock}
        variant="primary"
        className={`w-full py-3 px-4 font-lato text-[10px] font-bold uppercase tracking-[0.2em] transition-all duration-300 ${added ? 'bg-[var(--verde-musgo)] border-[var(--verde-musgo)]' : ''}`}
        aria-label={isOutOfStock ? "Produto Indisponível" : `Adicionar ${product.name} à sacola`}
      >
        {added ? (
          <div className="flex items-center justify-center gap-2">
            <Check size={14} strokeWidth={3} />
            <span>Na Sacola</span>
          </div>
        ) : isOutOfStock ? (
          'Indisponível'
        ) : (
          <div className="flex items-center justify-center gap-2">
            <ShoppingBag size={14} />
            <span>Comprar</span>
          </div>
        )}
      </Button>
    </div>
  </div>
</div>
```

### 6.4 CategoryPage - Adicionar Breadcrumb

```tsx
import Breadcrumbs from '../components/Breadcrumbs';

// No return:
<div className="bg-[var(--branco-off-white)] min-h-screen">
  <Breadcrumbs />
  <SEO ... />
  
  {/* Resto do código */}
</div>
```

---

## 7. Validação das Correções

### 7.1 Testes a Executar

```bash
# Testar Hero corrections
npm run test:e2e -- catalog-products.spec.ts --grep "Hero section"

# Testar Shop corrections
npm run test:e2e -- catalog-products.spec.ts --grep "Product listing"

# Testar Sort corrections
npm run test:e2e -- catalog-products.spec.ts --grep "Sort by"

# Testar todos
npm run test:e2e -- catalog-products.spec.ts
```

### 7.2 Validação Manual

1. ✅ Backend está responding em `/api/categories`
2. ✅ Backend tem pelo menos 3-5 produtos
3. ✅ Frontend aponta para URL correta
4. ✅ Hero section tem botões com role="button"
5. ✅ ShopPage tem seletor de ordenação
6. ✅ ProductCard tem data-testid

---

## 8. Conclusões

### 8.1 Causa Raiz

**Problema Principal**: Frontend foi implementado sem considerar requisitos de testes E2E

**Evidências**:
- Componentes sem attributes de acessibilidade (role, aria-label)
- Falta de data-testid para estabilidade dos testes
- UI de ordenação não implementada
- Backend pode não estar acessível

### 8.2 Impacto

- **34 testes falhando** (75.6% de falha)
- **Tempo estimado para correção**: 6-8 horas
- **Complexidade**: Baixa-Média (código existe, precisa ajustes)

### 8.3 Próximos Passos Imediatos

1. ✅ **Corrigir Hero.tsx** (5 min)
2. ✅ **Corrigir ShopPage - Sort UI** (30 min)
3. ✅ **Adicionar data-testid** (30 min)
4. ✅ **Verificar backend connectivity** (10 min)
5. ✅ **Popular dados de teste** (15 min)

**Total Fase 1**: ~1.5 horas para ~50% de melhoria

---

## 9. Anexos

### 9.1 Arquivos Analisados
- `frontend/src/components/Hero.tsx` (78 linhas)
- `frontend/src/components/ProductCard.tsx` (223 linhas)
- `frontend/src/pages/ShopPage.tsx` (135 linhas)
- `frontend/src/pages/CategoryPage.tsx` (178 linhas)
- `frontend/src/pages/SearchPage.tsx` (129 linhas)
- `frontend/src/pages/ProductPage.tsx` (930 linhas)
- `frontend/src/components/Breadcrumbs.tsx` (66 linhas)
- `backend/src/main/java/.../ProductController.java` (186 linhas)
- `backend/src/main/java/.../CategoryController.java` (102 linhas)

### 9.2 Estatísticas
- Total de testes na seção: 45
- Testes passando: 11
- Testes falhando: 34
- Taxa de falha: 75.6%
- Tempo estimado para correção: 6-8 horas

---

**Fim do Relatório de Investigação**
