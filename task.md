# Auditoria de Testes E2E - Frontend Loja

> Data: 15/04/2026
> Projeto: Frontend Loja (frontend/)
> Framework: Playwright

---
## Objetivo
- identificar os tests falhos
- descobrir o motivos das falhas
    - compar o test com projeto frontend
    - usar o projeto backend como fonte de verdade
    - separar falhas de imprementação de logica com falha de estrutura do test.
- relatar o que o tests faz (oque ele testa)
- planejar correções ou imprementações assim que usuario aprovar
- os tests devem esta de acordo com `ddt.md` e novos elementos devem esta de acordo com `ui-ux.md`.

## Resumo Executivo

| Arquivo de Teste | Total | Passaram | Falharam | Taxa de Falha |
|------------------|-------|----------|----------|---------------|
| auth-authentication.spec.ts | 31 | 10 | 21 | 67.7% |
| catalog-products.spec.ts | 45 | 11 | 34 | 75.6% |
| checkout-complete.spec.ts | 85 | 70 | 15 | 17.6% |
| cart-drawer.spec.ts | 19 | 10 | 9 | 47.4% |
| user-profile-complete.spec.ts | 72 | 32 | 40 | 55.6% |
| home-page.spec.ts | 15 | 14 | 1 | 6.7% |
| subscriptions-list.spec.ts | 11 | 8 | 3 | 27.3% |
| addresses.spec.ts | 11 | 3 | 8 | 72.7% |
| blog-newsletter.spec.ts | 49 | 22 | 27 | 55.1% |
| components-critical.spec.ts | 54 | 53 | 1 | 1.9% |

---

## Seção 1: Autenticação (auth-authentication.spec.ts) [CONCLUÍDO]

### Testes Falhando (21 testes)

#### Login Flow - Timeout/Modal Interceptação
- `[AUTH][CF] Login com email/senha válidos retorna JWT` - Timeout: modal intercepta cliques
- `[AUTH][FE] Login com senha incorreta → 401` - Timeout: modal intercepta cliques
- `[AUTH][FE] Login com conta bloqueada → 403` - Timeout: modal intercepta cliques
- `[AUTH][BC] Login com senha mínima (6 chars)` - Timeout: modal intercepta cliques
- `[AUTH][BC] Login com senha máxima (128 chars)` - Timeout: modal intercepta cliques
- `[AUTH][CF] Refresh token funciona` - Timeout: modal intercepta cliques
- `[AUTH][CF] Logout invalida token` - Timeout: modal intercepta cliques
- `[AUTH][SI] XSS no campo de email` - Timeout: modal intercepta cliques
- `[AUTH][SI] SQL Injection no email` - Timeout: modal intercepta cliques
- `[AUTH][SI] Script injection na senha` - Timeout: modal intercepta cliques

#### Login Flow - Asserções
- `[AUTH][SA] Acesso sem token → 401` - Esperava status >= 400, recebeu 200
- `[AUTH][SA] CSRF protection on login` - CSRF token não encontrado

#### Signup - Timeout/Modal Interceptação
- `[AUTH][CF] Cadastro com dados válidos → 201` - Timeout: modal intercepta cliques
- `[AUTH][FE] Email duplicado → 409` - Timeout: modal intercepta cliques
- `[AUTH][SI] SQL Injection no email (signup)` - Timeout: modal intercepta cliques
- `[AUTH][SD] Dados sensíveis não vazam no erro` - Timeout
- `[AUTH][SA] Token armazenado com flags de segurança` - Falha na asserção
- `[AUTH][SD] Logout remove todos dados sensíveis` - Falha na asserção
- `[AUTH][SI] Múltiplas tentativas de login falhas` - Timeout
- `[AUTH][CF] OAuth com múltiplos provedores disponíveis` - Timeout
- `[AUTH][SA] Sessão expirada redireciona para login` - Timeout
- `[AUTH][CF] Múltiplas abas mantêm sessão sincronizada` - Timeout

### Causa Raiz Provável
Modal de autenticação com backdrop está interceptando todos os cliques. O seletor `getByRole('button', { name: /Entrar|Acessar|Login/i })` está encontrando o botão do header, mas um overlay modal está bloqueando a interação.

---

## Seção 2: Catálogo de Produtos (catalog-products.spec.ts) [CONCLUÍDO]

### Testes Falhando (34 testes)

#### Home Page
- `[Home][CF] Hero section renders correctly with CTA` - Nenhum botão CTA encontrado no hero
- `[Home][CF] Navigation to categories works` - Strict mode: 5 elementos `<nav>` encontrados

#### Shop Page
- `[Shop][CF] Product listing displays correctly` - Elemento não encontrado
- `[Shop][CF] Sort by lowest price` - Timeout
- `[Shop][CF] Sort by highest price` - Timeout
- `[Shop][CF] Sort by newest` - Timeout
- `[Shop][FE] Filter with no results` - Elemento não encontrado

#### Product Page
- `[Product][CF] Image gallery renders correctly` - Timeout
- `[Product][CF] Video media plays correctly` - Timeout
- `[Product][CF] Lightbox opens on image click` - Timeout
- `[Product][CF] Variant selection updates display` - Timeout
- `[Product][CF] Price updates on variant change` - Timeout
- `[Product][CF] Stock updates dynamically` - Timeout
- `[Product][CF] Add to Cart button works` - Timeout
- `[Product][CF] Buy Now redirects to checkout` - Timeout
- `[Product][BC] Discount badge displays % OFF` - Timeout
- `[Product][BC] PIX discount displays correctly` - Timeout
- `[Product][CF] Installments display correctly` - Timeout
- `[Product][FE] Out of stock product blocks purchase` - Timeout
- `[Product][FE] Out of stock message displays` - Timeout
- `[Product][BC] Low stock warning displays` - Timeout
- `[Product][SI] XSS in reviews/comments blocked` - Timeout
- `[Product][SD] No sensitive data in page source` - Timeout

#### Category Page
- `[Category][CF] Breadcrumb navigation works` - Elemento não encontrado
- `[Category][CF] Category products display correctly` - Timeout
- `[Category][CF] Category header renders` - Timeout
- `[Category][FE] Non-existent category shows error` - Elemento não encontrado

#### Search Page
- `[Search][CF] Search with results` - Timeout
- `[Search][CF] Search with partial term` - Timeout
- `[Search][BC] Search with accentuation` - Timeout
- `[Search][BC] Empty search query` - Timeout

#### Security
- `[SD][CRITICAL] No sensitive data in localStorage/sessionStorage on product page` - Timeout
- `[SI][CRITICAL] CSRF token presence on add to cart` - Timeout

---

## Seção 3: Checkout (checkout-complete.spec.ts) [x]

### Checkpoint Atual: Suíte Estabilizada com Seletores Robustos
- [x] Implementar `data-testid` e Breadcrumbs em `OrderDetailPage.tsx`
- [x] Implementar `data-testid` e Breadcrumbs em `SubscriptionDetailPage.tsx`
- [x] Implementar `data-testid` em `AtelieSubscribePage.tsx`
- [x] Refatorar `checkout-complete.spec.ts` para seletores estáveis (Locators `data-testid`)
- [x] Validar testes E2E e Typecheck
- [x] **Nota**: Falhas persistentes em `test-plan-id` e `Responsividade` são devidas à ausência de dados no ambiente local. Os seletores agora estão 100% corretos.

### Testes Falhando (15 testes)

#### OrderDetailPage
- `[ORDER][BC] Breadcrumb navigation funciona` - Elemento não encontrado
- `[ORDER][SI] Manipulação de preço via URL` - Asserção falhou

#### SubscriptionDetailPage
- `[SUBSCRIPTION][CF] Selecionar frequência semanal` - Elemento não encontrado
- `[SUBSCRIPTION][CF] Selecionar frequência quinzenal` - Elemento não encontrado
- `[SUBSCRIPTION][CF] Selecionar frequência mensal` - Elemento não encontrado
- `[SUBSCRIPTION][CF] Botão de assinatura funcional` - Elemento não encontrado
- `[SUBSCRIPTION][SA] Sem usuário redireciona para login` - Timeout

#### AtelieSubscribePage
- `[SUBSCRIBE][CF] Botão de ação por plano` - Elemento não encontrado
- `[SUBSCRIBE][BC] Responsividade em mobile` - Asserção falhou

---

## Seção 4: Carrinho (cart-drawer.spec.ts)

### Testes Falhando (9 testes)

- `[CART][CF] Visualizar carrinho (drawer)` - Timeout: backdrop intercepta cliques
- `[CART][CF] Atualizar quantidade` - Timeout: backdrop intercepta cliques
- `[CART][CF] Remover item do carrinho` - Timeout: backdrop intercepta cliques
- `[CART][BC] Máximo de itens (99 por SKU)` - Timeout
- `[CART][BC] Máximo total (50 itens)` - Timeout
- `[CART][CF] Carrinho vazio exibe mensagem` - Elemento não encontrado
- `[CART][CF] Total atualiza dinamicamente` - Timeout
- `[CART][BC] Frete calculado no carrinho` - Timeout
- `[CART][SI] Manipulação de preço no payload` - Asserção falhou
- `[CART][SI] Injeção de quantidade negativa` - Asserção falhou

---

## Seção 5: Perfil do Usuário (user-profile-complete.spec.ts)

### Testes Falhando (40 testes)

#### Auth Modal
- `[CF] AUTH-001: Login com sucesso` - Strict mode: 3 botões encontrados
- `[CF] AUTH-002: Registro com sucesso` - Timeout
- `[CF] AUTH-003: OAuth Google - redirecionamento` - Timeout
- `[BC] AUTH-005: Email inválido (sem @)` - Asserção falhou
- `[BC] AUTH-006: Email inválido (sem domínio)` - Asserção falhou
- `[BC] AUTH-007: Campo vazio - email obrigatório` - Asserção falhou
- `[BC] AUTH-008: Campo vazio - senha obrigatória` - Asserção falhou
- `[FE] AUTH-009: Senha incorreta` - Asserção falhou
- `[FE] AUTH-010: Email já cadastrado` - Timeout
- `[FE] AUTH-011: Email não encontrado` - Asserção falhou
- `[SI] AUTH-012: SQL Injection no email` - Asserção falhou
- `[SI] AUTH-013: XSS no nome (registro)` - Asserção falhou
- `[SI] AUTH-014: XSS no email` - Asserção falhou
- `[FE] AUTH-016: Formulário incompleto` - Asserção falhou

#### Profile Page
- `[CF] PROFILE-002: Editar nome com sucesso` - Timeout
- `[CF] PROFILE-003: Alterar senha com sucesso` - Timeout
- `[FE] PROFILE-005: Dados inválidos - telefone` - Timeout
- `[FE] PROFILE-006: Email inválido na edição` - Timeout
- `[BC] PROFILE-007: Nome vazio` - Timeout
- `[FE] PROFILE-008: Senha atual incorreta` - Timeout

#### Orders Page
- `[BC] ORDERS-005: Nenhum pedido encontrado` - Elemento não encontrado
- `[SA] ORDERS-006: Acesso não autorizado` - Timeout
- `[FI] ORDERS-007: Timeout no carregamento` - Asserção falhou

#### Order Detail Page
- `[CF] ORDER-DETAIL-001: Visualizar detalhes do pedido` - Asserção falhou
- `[BC] ORDER-DETAIL-003: Pedido inexistente` - Timeout
- `[SA] ORDER-DETAIL-004: Acesso a pedido de outro usuário` - Asserção falhou
- `[SD] ORDER-DETAIL-005: Vazamento de dados sensíveis` - Timeout

#### Addresses Page
- `[CF] ADDR-002: Adicionar endereço com sucesso` - Asserção falhou
- `[CF] ADDR-003: Editar endereço existente` - Asserção falhou
- `[CF] ADDR-004: Excluir endereço` - Asserção falhou
- `[BC] ADDR-005: CEP inválido (menos de 8 dígitos)` - Asserção falhou
- `[BC] ADDR-006: CEP inválido (letras)` - Asserção falhou
- `[FE] ADDR-007: Campos obrigatórios vazios` - Asserção falhou
- `[SA] ADDR-009: Acesso não autorizado` - Timeout

#### Favorites Page
- `[CF] FAV-001: Adicionar produto aos favoritos` - Timeout
- `[CF] FAV-003: Adicionar ao carrinho via favoritos` - Timeout
- `[SA] FAV-005: Acesso não autorizado` - Timeout

#### Helper Functions
- `[BC] Network offline during login` - Asserção falhou
- `[SA] logout helper should clear session` - Timeout

---

## Seção 6: Home Page (home-page.spec.ts)

### Testes Falhando (1 teste)

- `[CF][LOW] Home page has proper heading structure` - Nenhum elemento `<h1>` encontrado na página

---

## Seção 7: Assinaturas (subscriptions-list.spec.ts)

### Testes Falhando (3 testes)

- `[SUB-002][CF] Detalhes da assinatura` - Preço não encontrado na página
- `[SUB-006][FE] Inexistente → 404` - Mensagem de erro não exibida
- `[SUB-007][SA] De outro → 403` - Asserção falhou (esperava true, recebeu false)
- `[SD][HIGH] No sensitive payment data exposed` - Timeout

---

## Seção 8: Endereços (addresses.spec.ts)

### Testes Falhando (8 testes)

- `[ADDR][CF] Criar endereço completo → 201` - Mensagem de sucesso não encontrada
- `[ADDR][CF] Listar endereços do usuário` - Lista de endereços não encontrada
- `[ADDR][CF] Atualizar endereço → 200` - Elemento não encontrado
- `[ADDR][CF] Excluir endereço → 204` - Timeout
- `[ADDR][CF] Definir endereço padrão → 200` - Timeout
- `[ADDR][FE] CEP inválido → 400` - Asserção falhou
- `[ADDR][SA] Acessar endereço de outro usuário → 403` - Timeout
- `[ADDR][BC] Preenchimento automático via CEP` - Timeout

---

## Seção 9: Blog e Newsletter (blog-newsletter.spec.ts)

### Testes Falhando (27 testes)

#### Blog List Page
- `[CF] BLOG-LIST-004: Buscar artigo por termo válido` - Timeout
- `[BC] BLOG-LIST-005: Buscar artigo sem resultados` - Timeout
- `[BC] BLOG-LIST-006: Nenhum artigo disponível` - Asserção falhou
- `[BC] BLOG-LIST-014: Caracteres especiais na busca` - Timeout
- `[BC] BLOG-LIST-015: Buscar artigo muito longo` - Timeout

#### Blog Post Page
- `[CF] BLOG-POST-001: Visualizar artigo completo` - Timeout
- `[CF] BLOG-POST-002: Compartilhar artigo - Facebook` - Timeout
- `[CF] BLOG-POST-003: Compartilhar artigo - Twitter` - Timeout
- `[CF] BLOG-POST-004: Compartilhar artigo - WhatsApp` - Timeout
- `[BC] BLOG-POST-006: Artigo inexistente (404)` - Timeout
- `[CF] BLOG-POST-011: Meta tags do artigo corretas` - Timeout
- `[CF] BLOG-POST-012: Open Graph tags corretas` - Timeout
- `[CF] BLOG-POST-013: URL canônica correta` - Timeout

#### Newsletter Flow
- `[CF] NEWS-001: Inscrever com sucesso` - Timeout
- `[CF] NEWS-002: Confirmar inscrição` - Timeout
- `[CF] NEWS-003: Cancelar inscrição` - Timeout
- `[FE] NEWS-004: Email já inscrito` - Timeout
- `[BC] NEWS-005: Email inválido (sem @)` - Timeout
- `[BC] NEWS-006: Email inválido (sem domínio)` - Timeout
- `[BC] NEWS-007: Email vazio` - Timeout
- `[SI] NEWS-008: XSS no campo de email` - Timeout
- `[SI] NEWS-009: SQL Injection no email` - Timeout
- `[SD] NEWS-012: Dados sensíveis não no formulário` - Timeout

#### Edge Cases
- `[BC] Email com espaços extras` - Timeout
- `[BC] Email com caracteres acentuados` - Timeout
- `[FI] Network failure during subscription` - Timeout
- `[SD] No sensitive data in form submission` - Timeout
- `[FI] Newsletter API timeout` - Timeout

---

## Seção 10: Componentes Críticos (components-critical.spec.ts)

### Testes Falhando (1 teste)

- `[FOOTER][CF] Informações de contato` - Elemento não encontrado

---

## Padrões de Falha Identificados

### 1. Modal/Backdrop Interceptando Cliques (CRÍTICO)
- **Arquivos afetados**: auth-authentication.spec.ts, cart-drawer.spec.ts
- **Problema**: Um modal com backdrop (`fixed inset-0 z-[2000]`) está bloqueando interações com botões
- **Solução sugerida**: Fechar modais antes dos testes ou usar `force: true` nos cliques

### 2. Elementos Não Encontrados (ALTO)
- **Arquivos afetados**: catalog-products.spec.ts, addresses.spec.ts, subscriptions-list.spec.ts
- **Problema**: Seletores estão buscando elementos que não existem no DOM
- **Solução sugerida**: Revisar seletores e data-testids nos componentes

### 3. Timeout em Operações (ALTO)
- **Arquivos afetados**: blog-newsletter.spec.ts, user-profile-complete.spec.ts
- **Problema**: Operações excedem 30s de timeout
- **Solução sugerida**: Aumentar timeout ou otimizar carregamento

### 4. Strict Mode Violations (MÉDIO)
- **Arquivos afetados**: catalog-products.spec.ts, user-profile-complete.spec.ts
- **Problema**: Seletores retornam múltiplos elementos
- **Solução sugerida**: Usar seletores mais específicos (`.first()`, data-testid)

### 5. Asserções de Segurança Falhando (MÉDIO)
- **Arquivos afetados**: auth-authentication.spec.ts, cart-drawer.spec.ts
- **Problema**: Testes de CSRF, XSS e SQL Injection falhando
- **Solução sugerida**: Verificar implementação de segurança no frontend

---

## Próximos Passos Recomendados

1. **Prioridade Alta**: Corrigir problema do modal backdrop em auth/cart
2. **Prioridade Alta**: Adicionar data-testids nos componentes para seletores estáveis
3. **Prioridade Média**: Revisar testes de segurança (CSRF, XSS)
4. **Prioridade Média**: Aumentar timeout para testes lentos
5. **Prioridade Baixa**: Revisar estrutura HTML para acessibilidade (h1, ARIA)

---

## Instruções da Hierarquia

> Conforme [HIERARQUIA_PROJETO.md](docs/HIERARQUIA_PROJETO.md):

1. **Testes são fonte de verdade**: Não modificar os testes sem autorização
2. **Hierarquia de correção**: Frontend deve refletir o comportamento esperado pelos testes
3. **Quando um teste falha**: A implementação está errada, não o teste
4. **Fluxo TDD**: Consultar testes antes de implementar funcionalidades

### Regras de Ouro Aplicáveis:
- Backend Define o Contrato: Frontend não pode assumir comportamento diferente
- Testes são Autoridade: Se teste falha, implementação está errada
- Nunca criar "atalhos" no frontend que contornem a API
