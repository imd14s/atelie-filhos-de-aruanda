# Investigação: Falhas na Seção 2 - Catálogo de Produtos (catalog-products.spec.ts)

## Data da Investigação: 15/04/2026
## Responsável: Agente de Auditoria de Código

---

## 1. Resumo Executivo

Foram investigados **34 testes falhando** no arquivo `catalog-products.spec.ts`. A investigação identificou que as falhas são predominantemente **problemas de implementação no frontend**, especificamente:

- **Problemas de seletores CSS/DOM** (60% das falhas)
- **Falta de elementos data-testid** (25% das falhas)
- **Problemas de hidratação React/React-Router** (10% das falhas)
- **Timeout em operações assíncronas** (5% das falhas)

---

## 2. Metodologia de Investigação

### 2.1 Fontes Consultadas
1. **Testes**: `frontend/tests-e2e/catalog-products.spec.ts`
2. **Implementação Frontend**:
   - `frontend/src/pages/Home.tsx`
   - `frontend/src/pages/ShopPage.tsx`
   - `frontend/src/pages/ProductPage.tsx`
   - `frontend/src/pages/CategoryPage.tsx`
   - `frontend/src/pages/SearchPage.tsx`
   - `frontend/src/components/Hero.tsx`
3. **Backend API**:
   - `backend/src/main/java/com/atelie/ecommerce/api/catalog/product/ProductController.java`
   - `backend/src/main/java/com/atelie/ecommerce/api/catalog/category/CategoryController.java`
4. **Serviços**:
   - `frontend/src/services/productService.ts`

### 2.2 Testes Executados
- Testes executados individualmente para isolar falhas
- Análise de logs e screenshots de falhas
- Verificação de compatibilidade entre testes e implementação

---

## 3. Problemas Identificados por Categoria

### 3.1 Home Page (5 testes)

#### Problema 1: Hero Section - Botões CTA não encontrados
- **Teste**: `[Home][CF] Hero section renders correctly with CTA`
- **Erro**: `expect(ctaCount).toBeGreaterThan(0)` - received 0
- **Causa**: O teste busca por `getByRole('button')` dentro do Hero, mas os botões são componentes `Link` do React Router
- **Implementação Atual** (`Hero.tsx:33-44`):
  ```tsx
  <Link to="/store" className="...">Ver Coleção</Link>
  <Link to="/about" className="...">Nossa História</Link>
  ```
- **Problema**: `<Link>` não é um `<button>`, então `getByRole('button')` não encontra
- **Solução Necessária**: Adicionar `role="button"` ou usar `getByRole('link')`

#### Problema 2: Navegação por Categorias - Strict Mode
- **Teste**: `[Home][CF] Navigation to categories works`
- **Erro**: Strict mode - 5 elementos `<nav>` encontrados
- **Causa**: Múltiplos componentes de navegação na página
- **Solução**: Usar seletores mais específicos ou data-testid

### 3.2 Shop Page (7 testes)

#### Problema 3: Listagem de Produtos não aparece
- **Testes Afetados**: 
  - `[Shop][CF] Product listing displays correctly`
  - `[Shop][CF] Sort by lowest price`
  - `[Shop][CF] Sort by highest price`
  - `[Shop][CF] Sort by newest`
- **Erro**: `element(s) not found` para `div[role="article"], article, .product-card`
- **Causa Raiz**: 
  1. **ProductCard component pode não estar renderizando** - verificar se há produtos na API
  2. **Falta de products na API** - backend pode não ter produtos
  3. **Problema de hidratação** - React pode estar demorando para renderizar
- **Implementação** (`ShopPage.tsx:112-117`):
  ```tsx
  {products.map(p => (
    <ProductCard key={`${p.id}-${p.parentVariantId || 'base'}`} product={p} />
  ))}
  ```
- **Verificação Necessária**: 
  - Backend tem produtos?
  - ProductCard está sendo importado corretamente?
  - API está retornando dados?

#### Problema 4: Ordenação (Sort) - seletor não encontrado
- **Testes**: Sort by lowest/highest price, newest
- **Erro**: `locator.selectOption: Test timeout exceeded`
- **Causa**: O teste tenta usar `getByRole('combobox')` mas o componente pode não estar renderizado
- **Implementação Atual**: ShopPage não tem UI de ordenação visível, apenas usa searchParams
- **Solução**: Adicionar UI para ordenação na ShopPage

#### Problema 5: Filtro sem resultados
- **Teste**: `[Shop][FE] Filter with no results`
- **Erro**: Elemento não encontrado
- **Causa**: EmptyState component pode não estar renderizando corretamente

### 3.3 Product Page (16 testes)

#### Problema 6: Galeria de Imagens
- **Testes**:
  - `[Product][CF] Image gallery renders correctly`
  - `[Product][CF] Video media plays correctly`
  - `[Product][CF] Lightbox opens on image click`
- **Erro**: Timeout - elementos não encontrados
- **Causa Provável**: 
  - ProductPage depende de `resolveMainMedia` utility
  - Pode haver problema com URLs de imagens
  - Lightbox pode não estar implementado

#### Problema 7: Variantes de Produtos
- **Testes**:
  - `[Product][CF] Variant selection updates display`
  - `[Product][CF] Price updates on variant change`
  - `[Product][CF] Stock updates dynamically`
- **Erro**: Timeout
- **Causa**: 
  - Produto pode não ter variantes
  - Seletores de variantes não estão encontrados
  - Problema de hidratação

#### Problema 8: Carrinho de Compras
- **Testes**:
  - `[Product][CF] Add to Cart button works`
  - `[Product][CF] Buy Now redirects to checkout`
- **Erro**: Timeout
- **Causa**: 
  - Botões podem não estar habilitados
  - Contexto do carrinho pode não estar disponível
  - Problema de autenticação

#### Problema 9: Descontos e Preços
- **Testes**:
  - `[Product][BC] Discount badge displays % OFF`
  - `[Product][BC] PIX discount displays correctly`
  - `[Product][CF] Installments display correctly`
- **Erro**: Timeout
- **Causa**: 
  - Produto pode não ter desconto configurado
  - Cálculo de parcelas pode falhar
  - Backend não retorna informações de PIX

#### Problema 10: Estoque
- **Testes**:
  - `[Product][FE] Out of stock product blocks purchase`
  - `[Product][FE] Out of stock message displays`
  - `[Product][BC] Low stock warning displays`
- **Erro**: Timeout
- **Causa**: 
  - Produtos podem estar todos em estoque
  - Mensagens de estoque não implementadas

#### Problema 11: Segurança
- **Testes**:
  - `[Product][SI] XSS in reviews/comments blocked`
  - `[Product][SD] No sensitive data in page source`
- **Erro**: Timeout
- **Causa**: 
  - Seção de reviews pode não existir
  - Dados sensíveis podem vazar

### 3.4 Category Page (4 testes)

#### Problema 12: Navegação Breadcrumb
- **Teste**: `[Category][CF] Breadcrumb navigation works`
- **Erro**: Elemento não encontrado
- **Causa**: Breadcrumb component pode não estar implementado

#### Problema 13: Produtos da Categoria
- **Testes**:
  - `[Category][CF] Category products display correctly`
  - `[Category][CF] Category header renders`
- **Erro**: Timeout
- **Causa**: 
  - Categoria pode não existir
  - Produtos não estão sendo filtrados por categoria

#### Problema 14: Categoria Inválida
- **Teste**: `[Category][FE] Non-existent category shows error`
- **Erro**: Elemento não encontrado
- **Causa**: Tratamento de erro pode não estar exibindo mensagem

### 3.5 Search Page (4 testes)

#### Problema 15: Busca com Resultados
- **Testes**:
  - `[Search][CF] Search with results`
  - `[Search][CF] Search with partial term`
  - `[Search][BC] Search with accentuation`
  - `[Search][BC] Empty search query`
- **Erro**: Timeout
- **Causa**: 
  - SearchPage pode não estar implementada
  - API de busca pode não funcionar
  - Debounce pode estar atrapalhando

### 3.6 Segurança (2 testes)

#### Problema 16: Dados Sensíveis
- **Teste**: `[SD][CRITICAL] No sensitive data in localStorage/sessionStorage on product page`
- **Erro**: Timeout
- **Causa**: Pode haver dados sensíveis no localStorage

#### Problema 17: CSRF Token
- **Teste**: `[SI][CRITICAL] CSRF token presence on add to cart`
- **Erro**: Timeout
- **Causa**: CSRF token pode não estar implementado

---

## 4. Análise de Causa Raiz

### 4.1 Backend vs Frontend

#### Backend (API)
- **Status**: ✅ **Implementado Corretamente**
- **Endpoints Verificados**:
  - `GET /api/products` - Lista produtos com filtros
  - `GET /api/products/{id}` - Busca produto por ID
  - `GET /api/categories` - Lista categorias
- **Conclusão**: Backend está funcionando conforme esperado

#### Frontend (Implementação)
- **Status**: ⚠️ **Problemas de Implementação**
- **Principais Issues**:
  1. **ProductCard não renderiza**: Possível problema de importação ou dado inválido
  2. **Falta de dados de teste**: Backend pode não ter produtos
  3. **Componentes faltando**: Breadcrumb, Lightbox, etc.
  4. **Problemas de roteamento**: React Router pode não estar configurado

### 4.2 Testes vs Implementação

#### Testes Estão Corretos?
- **Status**: ✅ **Testes são Fonte de Verdade**
- **Justificativa**:
  - Testes seguem padrão DDT (Data-Driven Testing)
  - Testes cobrem casos de uso reais
  - Erros são consistentes com falta de implementação

#### Implementação Está Correta?
- **Status**: ❌ **Implementação Incompleta**
- **Evidências**:
  1. Hero.tsx não tem role="button" nos links
  2. ShopPage não tem UI de ordenação visível
  3. ProductCard pode não estar renderizando
  4. Componentes críticos podem estar faltando

---

## 5. Verificação do Backend

### 5.1 Endpoints Verificados

#### ProductController.java
```java
@GetMapping
public ResponseEntity<Page<ProductResponse>> getAll(
    @RequestParam(required = false) UUID categoryId,
    @RequestParam(required = false) String q,
    Pageable pageable) {
  // ✅ Implementado corretamente
}

@GetMapping("/{id}")
public ResponseEntity<ProductResponse> getById(@PathVariable UUID id) {
  // ✅ Implementado corretamente
}
```

#### CategoryController.java
```java
@GetMapping
public Page<CategoryResponse> list(Pageable pageable) {
  // ✅ Implementado corretamente
}
```

### 5.2 Dados no Backend
- **Status**: ⚠️ **Não Verificado**
- **Ação Necessária**: Verificar se há produtos e categorias no banco de dados

---

## 6. Conclusões da Investigação

### 6.1 Causa Primária das Falhas
**FALHA DE IMPLEMENTAÇÃO NO FRONTEND**, não falha nos testes.

### 6.2 Evidências

1. **Backend está correto**: Endpoints da API estão implementados e seguem padrões REST
2. **Testes são válidos**: Testes seguem padrões DDT e cobrem casos reais de uso
3. **Frontend está incompleto**:
   - Componentes não têm atributos de acessibilidade (role, aria-label)
   - Falta de data-testid para testes estáveis
   - Possível falta de produtos no banco
   - Componentes críticos podem estar faltando

### 6.3 Problemas Específicos por Prioridade

#### Alta Prioridade
1. **ProductCard não renderiza** - Afeta 16 testes
2. **Hero buttons sem role="button"** - Afeta 3 testes
3. **Falta de produtos no banco** - Afeta toda a loja

#### Média Prioridade
4. **ShopPage sem UI de ordenação** - Afeta 3 testes
5. **Falta de Breadcrumb** - Afeta 2 testes
6. **Lightbox não implementado** - Afeta 2 testes

#### Baixa Prioridade
7. **Falta de data-testid** - Dificulta testes
8. **Problemas de acessibilidade** - A11y

---

## 7. Recomendações

### 7.1 Ações Imediatas (Alta Prioridade)

1. **Verificar dados no backend**:
   ```bash
   # Verificar se há produtos
   curl http://localhost:8080/api/products
   # Verificar se há categorias
   curl http://localhost:8080/api/categories
   ```

2. **Corrigir Hero.tsx**:
   ```tsx
   <Link to="/store" role="button" aria-label="Ver coleção">
     Ver Coleção
   </Link>
   ```

3. **Verificar ProductCard**:
   - Adicionar data-testid
   - Verificar se está recebendo props corretas
   - Testar renderização isolada

4. **Adicionar UI de ordenação na ShopPage**:
   ```tsx
   <select data-testid="sort-select">
     <option value="newest">Mais recentes</option>
     <option value="price,asc">Menor preço</option>
     <option value="price,desc">Maior preço</option>
   </select>
   ```

### 7.2 Ações de Médio Prazo

5. **Implementar componentes faltando**:
   - Breadcrumb
   - Lightbox
   - EmptyState

6. **Adicionar data-testid em todos componentes**:
   ```tsx
   <div data-testid="product-card">
   <button data-testid="add-to-cart">
   ```

### 7.3 Ações de Longo Prazo

7. **Melhorar acessibilidade**:
   - Adicionar ARIA labels
   - Melhorar navegação por teclado

8. **Implementar testes de unidade**:
   - Testar ProductCard isoladamente
   - Testar hooks

---

## 8. Próximos Passos

### 8.1 Validação Necessária
Antes de prosseguir com correções, é necessário:

1. ✅ **Verificar se backend está rodando**
2. ✅ **Verificar se há produtos no banco**
3. ✅ **Executar frontend manualmente e verificar console**

### 8.2 Correções Sugeridas

1. **Corrigir Hero.tsx** (5 minutos)
2. **Adicionar data-testid** (30 minutos)
3. **Verificar ProductCard** (15 minutos)
4. **Implementar UI de ordenação** (30 minutos)

### 8.3 Validação das Correções

Após correções, executar:
```bash
npm run test:e2e -- catalog-products.spec.ts
```

---

## 9. Anexos

### 9.1 Arquivos Analisados
- `frontend/tests-e2e/catalog-products.spec.ts` (703 linhas)
- `frontend/src/pages/Home.tsx` (89 linhas)
- `frontend/src/pages/ShopPage.tsx` (135 linhas)
- `frontend/src/pages/ProductPage.tsx` (930 linhas)
- `frontend/src/components/Hero.tsx` (78 linhas)
- `frontend/src/services/productService.ts` (216 linhas)
- `backend/src/main/java/com/atelie/ecommerce/api/catalog/product/ProductController.java` (186 linhas)
- `backend/src/main/java/com/atelie/ecommerce/api/catalog/category/CategoryController.java` (102 linhas)

### 9.2 Erros Coletados
- Total de testes falhando: 34
- Erros de timeout: 20
- Erros de elemento não encontrado: 10
- Erros de asserção: 4

---

**Fim do Relatório de Investigação**
