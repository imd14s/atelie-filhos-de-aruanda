# 🧪 AUDITORIA E2E - FRONTEND LOJA (Ateliê Filhos de Aruanda)

## 📊 STATUS ATUAL DA COBERTURA E2E

### Estrutura Encontrada
- **Framework:** Playwright (configurado)
- **Diretório de Testes:** `/frontend/tests-e2e/`
- **Arquivos E2E Existentes:** 7 arquivos
- **Total de Testes E2E Estimados:** ~50 cenários
- **Cobertura Atual:** ~25% das funcionalidades

### Arquivos E2E Existentes
1. ✅ `checkout-flow.spec.ts` - 1 teste básico (adicionar ao carrinho)
2. ✅ `auth-profile.spec.ts` - 8 testes (login, signup, password reset, profile)
3. ✅ `discovery.spec.ts` - 8 testes (home, search, filters, product detail)
4. ✅ `checkout-orders.spec.ts` - 4 testes (checkout pathways, cart management)
5. ✅ `specialized.spec.ts` - 4 testes (subscriptions, favorites, reviews, newsletter)
6. ✅ `resilience-seo.spec.ts` - 5 testes (404, policies, SEO, responsive)
7. ✅ `visual-regression.spec.ts` - 1 teste (home page screenshot)

### Páginas do Sistema (38 páginas identificadas)
```
Páginas Principais:
- Home.tsx
- ShopPage.tsx
- ProductPage.tsx
- CategoryPage.tsx
- SearchPage.tsx
- CheckoutPage.tsx
- SubscriptionCheckoutPage.tsx

Páginas de Usuário:
- ProfilePage.tsx
- OrdersPage.tsx
- OrderDetailPage.tsx
- AddressesPage.tsx
- FavoritesPage.tsx
- ReviewsPage.tsx
- SavedCardsPage.tsx
- SubscriptionsPage.tsx
- SubscriptionDetailPage.tsx
- HistoryPage.tsx

Páginas de Blog:
- BlogListPage.tsx
- BlogPostPage.tsx

Páginas de Políticas/Info:
- AboutPage.tsx
- ContactPage.tsx
- FAQPage.tsx
- TermsOfUsePage.tsx
- ShippingPolicyPage.tsx
- ReturnsPolicyPage.tsx
- BenefitsPage.tsx
- EthicsPage.tsx
- AtelieSubscribePage.tsx

Páginas de Autenticação/Newsletter:
- PasswordResetPage.tsx
- VerifyNewsletter.tsx
- UnsubscribeNewsletter.tsx
```

---

## 🎯 PLANO DE AUDITORIA PARA 100% DE COBERTURA

### 📋 DIVISÃO POR AGENTES (4 Agentes Trabalhando SIMULTANEAMENTE)

---

## 🤖 AGENTE 1: FLUXO DE CATÁLOGO E PRODUTOS
**Responsabilidade:** Páginas de descoberta, catálogo e detalhes de produto

### Funcionalidades a Cobrir
1. **Home Page** (Home.tsx)
   - [CF] Hero section renderiza corretamente
   - [CF] Produtos em destaque carregam
   - [CF] Navegação para categorias funciona
   - [BC] Responsividade mobile/desktop
   - [FI] Timeout no carregamento de produtos

2. **Shop Page** (ShopPage.tsx)
   - [CF] Listagem de produtos
   - [CF] Filtros por categoria
   - [CF] Ordenação (preço, nome, relevância)
   - [BC] Paginação/infinite scroll
   - [FE] Filtro sem resultados

3. **Product Page** (ProductPage.tsx)
   - [CF] Galeria de imagens/mídia
   - [CF] Seleção de variante
   - [CF] Atualização de preço/estoque dinâmico
   - [CF] Botão "Adicionar ao Carrinho"
   - [BC] Preço promocional com % OFF
   - [FE] Produto sem estoque
   - [SD] Exposição de dados sensíveis

4. **Category Page** (CategoryPage.tsx)
   - [CF] Produtos da categoria específica
   - [CF] Breadcrumb funcional
   - [FE] Categoria inexistente

5. **Search Page** (SearchPage.tsx)
   - [CF] Busca com resultados
   - [BC] Busca vazia
   - [SI] Injeção no campo de busca
   - [FE] Termo com caracteres especiais

### Testes E2E a Criar/Expandir
```typescript
// Arquivo: catalog-products.spec.ts
// Estimativa: 35+ cenários DDT
```

---

## 🤖 AGENTE 2: FLUXO DE CARRINHO E CHECKOUT
**Responsabilidade:** Jornada de compra completa

### Funcionalidades a Cobrir
1. **Cart Drawer** (CartDrawer.tsx)
   - [CF] Abrir/fechar drawer
   - [CF] Visualizar itens
   - [CF] Alterar quantidade
   - [CF] Remover item
   - [BC] Carrinho vazio state
   - [FE] Item removido do estoque durante sessão
   - [SI] Manipulação de preço via localStorage

2. **Checkout Page** (CheckoutPage.tsx)
   - [CF] Fluxo completo guest
   - [CF] Fluxo completo autenticado
   - [CF] Cálculo de frete
   - [CF] Aplicação de cupom
   - [CF] Seleção de pagamento PIX
   - [CF] Seleção de pagamento Cartão
   - [BC] Cupom expirado
   - [BC] Frete para CEP inválido
   - [FE] Estoque insuficiente
   - [FE] Sessão expirada
   - [SI] Injeção de preço negativo
   - [SD] Vazamento de dados de cartão

3. **Subscription Checkout** (SubscriptionCheckoutPage.tsx)
   - [CF] Checkout de assinatura
   - [CF] Validação de plano
   - [FE] Plano indisponível

### Testes E2E a Criar/Expandir
```typescript
// Arquivo: cart-checkout-complete.spec.ts
// Estimativa: 45+ cenários DDT
```

---

## 🤖 AGENTE 3: FLUXO DE USUÁRIO E PERFIL
**Responsabilidade:** Autenticação, perfil e funcionalidades do cliente

### Funcionalidades a Cobrir
1. **Auth Modal** (AuthModal.tsx)
   - [CF] Login com sucesso
   - [CF] Registro com sucesso
   - [CF] OAuth Google
   - [BC] Senha fraca (< 6 caracteres)
   - [BC] Email inválido
   - [FE] Senha incorreta
   - [FE] Email já cadastrado
   - [SI] SQL Injection no email
   - [SI] XSS no nome
   - [SA] Token expirado

2. **Profile Page** (ProfilePage.tsx)
   - [CF] Visualizar dados pessoais
   - [CF] Editar dados
   - [CF] Alterar senha
   - [SA] Acesso sem autenticação → redirect

3. **Orders Page** (OrdersPage.tsx)
   - [CF] Listar pedidos
   - [CF] Filtrar por status
   - [BC] Nenhum pedido
   - [SA] Acesso não autorizado

4. **Order Detail Page** (OrderDetailPage.tsx)
   - [CF] Detalhes do pedido
   - [CF] Status timeline
   - [BC] Pedido inexistente
   - [SA] Acesso a pedido de outro usuário

5. **Addresses Page** (AddressesPage.tsx)
   - [CF] Listar endereços
   - [CF] Adicionar endereço
   - [CF] Editar endereço
   - [CF] Excluir endereço
   - [BC] CEP inválido
   - [FE] Campos obrigatórios vazios

6. **Favorites Page** (FavoritesPage.tsx)
   - [CF] Adicionar aos favoritos
   - [CF] Remover dos favoritos
   - [CF] Adicionar ao carrinho via favoritos
   - [BC] Lista vazia

7. **Reviews Page** (ReviewsPage.tsx)
   - [CF] Visualizar avaliações
   - [CF] Filtrar por nota
   - [SI] XSS em comentário

### Testes E2E a Criar/Expandir
```typescript
// Arquivo: user-profile-complete.spec.ts
// Estimativa: 50+ cenários DDT
```

---

## 🤖 AGENTE 4: FLUXOS ESPECIAIS, BLOG E SEO
**Responsabilidade:** Funcionalidades especiais, conteúdo e otimização

### Funcionalidades a Cobrir
1. **Blog List Page** (BlogListPage.tsx)
   - [CF] Listar artigos
   - [CF] Filtrar por categoria
   - [CF] Buscar artigo
   - [BC] Nenhum artigo
   - [SI] XSS no título

2. **Blog Post Page** (BlogPostPage.tsx)
   - [CF] Visualizar artigo completo
   - [CF] Compartilhar artigo
   - [CF] Navegar para posts relacionados
   - [BC] Artigo inexistente (404)
   - [SI] Script em comentários

3. **Newsletter Flow** (VerifyNewsletter.tsx, UnsubscribeNewsletter.tsx)
   - [CF] Inscrever com sucesso
   - [CF] Confirmar inscrição
   - [CF] Cancelar inscrição
   - [FE] Email já inscrito
   - [BC] Email inválido

4. **Policy Pages** (TermsOfUsePage, ShippingPolicyPage, ReturnsPolicyPage)
   - [CF] Conteúdo renderiza
   - [CF] Links internos funcionam
   - [SEO] Meta tags corretas

5. **Info Pages** (AboutPage, ContactPage, FAQPage, BenefitsPage, EthicsPage)
   - [CF] Conteúdo exibido
   - [CF] Formulário de contato (se aplicável)
   - [BC] Formulário vazio
   - [SI] Injeção no formulário de contato

6. **Password Reset** (PasswordResetPage.tsx)
   - [CF] Solicitar reset
   - [CF] Redefinir senha
   - [BC] Token expirado
   - [FE] Email não cadastrado

7. **Subscriptions** (SubscriptionsPage.tsx, SubscriptionDetailPage.tsx, AtelieSubscribePage.tsx)
   - [CF] Ver planos disponíveis
   - [CF] Detalhes da assinatura
   - [CF] Cancelar assinatura
   - [SA] Acesso não autorizado

8. **Saved Cards** (SavedCardsPage.tsx)
   - [CF] Listar cartões salvos
   - [CF] Adicionar novo cartão
   - [CF] Remover cartão
   - [SD] Número do cartão mascarado
   - [SA] Acesso não autorizado

9. **SEO & Metadata** (todas as páginas)
   - [CF] Title tag correto
   - [CF] Meta description
   - [CF] Open Graph tags
   - [CF] Canonical URL
   - [SEO] Estrutura de headings (h1, h2, h3)
   - [SEO] Dados estruturados (JSON-LD)

10. **Accessibility** (todas as páginas)
    - [CF] Navegação por teclado
    - [CF] Focus visível
    - [CF] Labels em formulários
    - [CF] Alt text em imagens

### Testes E2E a Criar/Expandir
```typescript
// Arquivos:
// - blog-newsletter.spec.ts (30+ cenários)
// - policies-info.spec.ts (25+ cenários)
// - subscriptions-cards.spec.ts (20+ cenários)
// - accessibility-seo.spec.ts (40+ cenários)
// Estimativa total: 115+ cenários DDT
```

---

## 📈 RESUMO DE COBERTURA ESTIMADA

| Agente | Cenários DDT Estimados | Funcionalidades |
|--------|------------------------|-----------------|
| **Agente 1** | 35+ | Catálogo, Produtos, Busca |
| **Agente 2** | 45+ | Carrinho, Checkout, Pagamentos |
| **Agente 3** | 50+ | Auth, Perfil, Pedidos, Endereços |
| **Agente 4** | 115+ | Blog, Newsletter, Policies, SEO, Accessibility |
| **TOTAL** | **245+ cenários** | **100% das funcionalidades** |

---

## 🔐 CATEGORIAS DDT APLICADAS

### Matriz de Cenários por Categoria
| Categoria | Descrição | % Estimada |
|-----------|-----------|------------|
| **[CF]** | Caminho Feliz | 40% |
| **[BC]** | Boundary Case | 15% |
| **[FE]** | Falha de Domínio | 20% |
| **[FI]** | Falha de Infra | 5% |
| **[SI]** | Segurança - Injeção | 8% |
| **[SA]** | Segurança - Access | 7% |
| **[SD]** | Segurança - Data | 5% |

---

## 📝 PADRÕES E2E A SEGUIR

### Estrutura de Arquivo E2E (DDT)
```typescript
/**
 * @file nome-do-fluxo.spec.ts
 * @description E2E tests for [Funcionalidade]
 * Follows the Data-Driven Testing (DDT) pattern.
 */

// --- Interfaces & Types ---
interface ScenarioName {
  input: string;
  expectedResult: 'success' | 'error';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  description: string;
}

// --- Test Matrices ---
const scenarioMatrix: readonly ScenarioName[] = [
  // [CF] Caminhos felizes
  { input: 'valid', expectedResult: 'success', securityLevel: 'LOW', description: '...' },
  // [BC] Boundary cases
  { input: 'boundary', expectedResult: 'success', securityLevel: 'LOW', description: '...' },
  // [FE] Domain failures
  { input: 'invalid', expectedResult: 'error', securityLevel: 'MEDIUM', description: '...' },
  // [SI/SA/SD] Security tests
  { input: 'malicious', expectedResult: 'error', securityLevel: 'CRITICAL', description: '...' },
];

// --- Tests ---
test.describe('Feature Name', () => {
  test.beforeEach(async ({ page }) => {
    // Setup comum
  });

  for (const scenario of scenarioMatrix) {
    test(`[${category}] ${scenario.description}`, async ({ page }) => {
      // Implementação do teste
    });
  }
});
```

### Checklist de Segurança E2E
- [ ] Injeção SQL/XSS em campos de entrada
- [ ] Broken Access Control (acesso não autorizado)
- [ ] Data Exposure (vazamento de dados sensíveis)
- [ ] Manipulação de preço/quantidade via payload
- [ ] Token/Session hijacking
- [ ] CSRF protection

---

## 🎯 MÉTRICAS DE SUCESSO

| Métrica | Atual | Meta Sprint 13 | Meta Final |
|---------|-------|----------------|------------|
| **Cenários E2E** | 50 | 150 | 245+ |
| **Cobertura de Páginas** | 25% | 75% | 100% |
| **Testes de Segurança** | 5 | 40 | 60+ |
| **Cobertura SEO** | 20% | 80% | 100% |
| **Acessibilidade** | 0% | 50% | 100% |

---

## 🚀 INSTRUÇÕES PARA EXECUÇÃO DOS AGENTES

### Cada agente deve:
1. Ler o arquivo `@.agents/skills/data-driven-testing/ddt.md`
2. Seguir a metodologia DDT com matrizes tipadas
3. Criar cenários para todas as categorias (CF, BC, FE, FI, SI, SA, SD)
4. Usar `readonly` para matrizes de dados
5. Documentar cada teste com categoria DDT no nome
6. Validar security invariants
7. Atualizar este arquivo com progresso

### Ordem de Priorização
1. **Primeiro:** Caminhos Felizes ([CF]) - fluxo principal funciona
2. **Segundo:** Boundary Cases ([BC]) - limites corretos
3. **Terceiro:** Falhas de Domínio ([FE]) - erros tratados
4. **Quarto:** Segurança ([SI], [SA], [SD]) - proteção contra ataques
5. **Quinto:** Falhas de Infra ([FI]) - resiliência

---

## 📊 STATUS DE EXECUÇÃO

### Agente 1 - Catálogo e Produtos
- [ ] Criar `catalog-products.spec.ts`
- [ ] Home Page: 5+ cenários
- [ ] Shop Page: 5+ cenários
- [ ] Product Page: 10+ cenários
- [ ] Category Page: 4+ cenários
- [ ] Search Page: 6+ cenários
- [ ] Security tests: 5+ cenários

### Agente 2 - Carrinho e Checkout
- [ ] Expandir `checkout-orders.spec.ts`
- [ ] Cart Drawer: 10+ cenários
- [ ] Checkout Guest: 8+ cenários
- [ ] Checkout Auth: 8+ cenários
- [ ] Subscription Checkout: 5+ cenários
- [ ] Payment flows: 10+ cenários
- [ ] Security tests: 4+ cenários

### Agente 3 - Usuário e Perfil
- [ ] Expandir `auth-profile.spec.ts`
- [ ] Auth Login/Signup: 15+ cenários
- [ ] Profile: 8+ cenários
- [ ] Orders: 6+ cenários
- [ ] Addresses: 8+ cenários
- [ ] Favorites: 5+ cenários
- [ ] Reviews: 5+ cenários
- [ ] Security tests: 3+ cenários

### Agente 4 - Blog, Newsletter, SEO
- [ ] Criar `blog-newsletter.spec.ts`
- [ ] Criar `policies-info.spec.ts`
- [ ] Criar `subscriptions-cards.spec.ts`
- [ ] Expandir `resilience-seo.spec.ts`
- [ ] Criar `accessibility.spec.ts`
- [ ] Blog: 15+ cenários
- [ ] Newsletter: 10+ cenários
- [ ] Policies: 15+ cenários
- [ ] Subscriptions: 12+ cenários
- [ ] Saved Cards: 8+ cenários
- [ ] SEO: 25+ cenários
- [ ] Accessibility: 20+ cenários

---

**Documento criado em:** 2026-04-09
**Última atualização:** 2026-04-09
**Metodologia:** Data-Driven Testing (DDT)
**Framework:** Playwright
**Meta:** 100% de cobertura E2E com foco em segurança
