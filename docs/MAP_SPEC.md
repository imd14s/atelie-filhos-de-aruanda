# 📋 MAPA DE ESPECIFICAÇÃO DE TESTES - Ateliê Filhos de Aruanda

## 📖 Introdução

Este documento define a estratégia de testes completa de todo o ecossistema Ateliê Filhos de Aruanda, segmentada por domínios arquiteturais.
Documento gerido sob a rigorosa metodologia **DDT (Data-Driven Testing)**, garantindo que o comportamento do sistema seja orientado por dados e cenários microscópicos de segurança.

> ⚠️ **REGRA FUNDAMENTAL**: Os testes DDT são a **FONTE DA VERDADE**. Se um teste falha e a especificação está correta, a implementação deve ser ajustada.

### Legenda de Categorias

| Prefixo | Significado | Descrição |
|---------|-------------|-----------|
| [CF] | Caminho Feliz | Sucesso padrão do fluxo de negócio |
| [BC] | Boundary Case | Limites, fronteiras e valores extremos |
| [FE] | Falha de Domínio | Erros de regras de negócio e validações |
| [FI] | Falha de Infra | timeouts, falhas de conectividade/APIs |
| [SI] | Segurança - Injeção | Proteção contra SQLi, XSS, Scripting |
| [SA] | Segurança - Access | RBAC, Auth, Broken Access Control |
| [SD] | Segurança - Data | Proteção contra vazamento de dados sensíveis |

---

# 1. 🏗️ BACKEND (Java / Spring Boot)

**Foco:** Regras de negócio core, persistência, segurança de transações e integrações de API.

## 📊 Cobertura de Testes (Jacoco)

| Métrica | Status Atual | Meta |
|---------|--------------|------|
| **Total de Testes DDT** | 2476 | - |
| **Cobertura de Linha** | 48.7% | 100% |
| **Cobertura de Branch** | 22.1% | 100% |
| **Testes Passando** | 2476/2476 | 100% |
| **Última Execução** | 11/04/2026 | - |

---

## 1.1 AUTENTICAÇÃO E AUTORIZAÇÃO (Identity Layer)
... (mantendo anterior) ...

---

## 1.4 SEGURANÇA DE PAGAMENTOS (Security Layer)

**Responsável:** `MercadoPagoSecurityService`
**Estratégia:** Zero Trust + HMAC Validation.

### 🕵️ Análise de Vetores de Ataque
- **Webhook Spoofing:** Atacante enviando notificações falsas de pagamento "approved".
- **Replay Attacks:** Reuso de notificações capturadas.
- **Resource ID Hijacking:** Usar IDs de recursos de outras contas.

#### 🗺️ Mapa de Cenários
- [CF] Webhook com X-Signature válida → 200 (OK)
- [SA] Webhook SEM X-Signature → 403 (FORBIDDEN)
- [SA] Webhook com X-Signature de outro ambiente → 403 (FORBIDDEN)
- [BC] Resource ID nulo ou vazio no HMAC → 403 (FORBIDDEN)
- [FI] Falha na delegação para Gateway (MP Down) → Log + 200 (Resiliência Webhook)

#### 📦 Matriz de Dados DDT
| ID | Topic | Signature | Status Esperado | Security Level |
|----|-------|-----------|-----------------|---------------|
| SEC01 | payment.created | VALID_HMAC | 200 | LOW |
| SEC02 | payment.created | INVALID_HMAC | 403 | CRITICAL |
| SEC03 | payment.created | MISSING | 403 | CRITICAL |
| SEC04 | subscription.updated | EXPIRED_TS | 403 | MEDIUM |

---

### 🕵️ Análise de Fronteiras
- Limites: email válido/inválido, senha mínima 6 caracteres, token expirado em 24h
- Ameaças: brute force, credential stuffing, token reuse

#### 🗺️ Mapa de Cenários
- [CF] Login admin retorna JWT → 200
- [CF] Login cliente via Google OAuth retorna JWT → 200
- [FE] Login com senha incorreta → 401
- [SI] SQL Injection no campo email → 400
- [SA] Cliente sem permissão tenta acessar /api/admin/** → 403

#### 📦 Matriz de Dados DDT
| ID | Email | Senha | expectedResult | securityLevel |
|----|-------|-------|----------------|---------------|
| T01 | admin@atelie.com | Admin@123 | 200 + JWT | LOW |
| T03 | admin@atelie.com | wrongpass | 401 | MEDIUM |
| T06 | <script>alert(1)</script>@test.com | test123 | 400 | CRITICAL |

---

## 1.2 CATÁLOGO DE PRODUTOS (Product Layer)

### 🕵️ Análise de Fronteiras
- Limites: preço > 0, peso > 0, SKU Único, estoque >= 0

#### 🗺️ Mapa de Cenários
- [CF] Criar produto completo → 201
- [BC] Preço no valor mínimo (0.01) → 201
- [FE] SKU duplicado → 409
- [SI] Path traversal em upload de imagem → 400

#### 📦 Matriz de Dados DDT
| ID | Título | Preço | Peso | Resultado |
|----|--------|-------|------|-----------|
| P01 | "Bolsa Couro" | 150.00 | 500 | 201 |
| P04 | "Hacker" | -10.00 | 500 | 400 (INVALID_PRICE) |

---

## 1.3 CARRINHO E CHECKOUT (Transaction Layer)

### 🕵️ Análise de Fronteiras
- Limites: Máximo 99 itens por SKU, máximo 50 itens totais no carrinho.
- Ameaças: Double spending, race condition em estoque, injeção de preço negativo.

#### 🗺️ Mapa de Cenários
- [CF] Checkout PIX gerando QR Code → 201
- [CF] Checkout com Cupom válido → 201
- [FE] Estoque insuficiente durante checkout → 409
- [SI] Manipulação de preço via payload (price manipulation) → 400

#### 📦 Matriz de Dados DDT
| ID | Método | Valor | Cupom | Resultado |
|----|--------|-------|-------|-----------|
| CH01 | PIX | 100.00 | - | 201 |
| CH03 | Cartão | -50.00 | - | 400 (FRAUD_DETECTED) |

---

## 1.5 CREATOR PROGRAM (Affiliate Layer)

**Responsável:** `CreatorService`, `CreatorCommissionService`
**Estratégia:** Manual Approval + Automated Coupon Attribution.

### 🕵️ Análise de Fronteiras e Regras
- Limites: Comissão máxima 5%, Waiting Period 7 dias.
- Ameaças: Auto-compra (creator usando próprio cupom), manipulação de taxa de comissão.

#### 🗺️ Mapa de Cenários
- [CF] Aprovação de criador gera cupom automaticamente → 200
- [CF] Cálculo de comissão pós-pagamento aprovado → Logic Verified
- [FE] Criador suspenso tenta acessar dashboard → 403
- [SA] Usuário comum tenta acessar /api/admin/creators → 403
- [BC] Liberação quinzenal de comissões com saldo exato → Processed

#### 📦 Matriz de Dados DDT
| ID | Role | Status | Ação | Resultado Esperado |
|----|------|--------|------|--------------------|
| CR01 | CREATOR | APPROVED | GET /api/creator | 200 |
| CR02 | CREATOR | PENDING | GET /api/creator | 403 |
| CR03 | ADMIN | ANY | POST /api/admin/creators/approve | 200 |
| CR04 | CUSTOMER | - | POST /api/admin/creators/approve | 403 |

---

# 2. 📊 DASHBOARD (React / Vite)

**Foco:** Interface administrativa, gestão de conteúdo, auditoria e RBAC visual.

## 📊 Cobertura de Testes (Vitest)

| Métrica | Status Atual | Meta |
|---------|--------------|------|
| **Total de Testes** | 111 | - |
| **Cobertura de Linha** | 38.4% | 100% |
| **Cobertura de Branch** | 29.1% | 100% |
| **Componentes Críticos** | 45/45 | 100% |

---

## 2.1 BLOG GESTÃO (Content Management)

**Artefato:** `dashboard/src/pages/blog/__tests__/BlogCategoryFlow.test.tsx`
**E2E:** `dashboard/tests-e2e/blog.spec.ts` (NOVO - 26 cenários)

### 🕵️ Análise de Fronteiras e Mutações
- Limites: Profundidade de categorias (max 5), tamanho do título do post.
- Mutação: Alterar ordem de exibição deve persistir no banco e refletir na UI.

#### 🗺️ Mapa de Cenários E2E (blog.spec.ts)
**Posts CRUD:**
- [CF] BP01: Criar artigo com dados válidos → Success
- [FE] BP02: Artigo sem título → Validation Error
- [FE] BP03: Artigo sem conteúdo → Validation Error
- [SI] BP04: SQL Injection no título → Error
- [SI] BP05: XSS no título → Error

**Video Embedding:**
- [CF] BV01: YouTube URL válido → Valid Player
- [CF] BV02: YouTube short URL válido → Valid Player
- [CF] BV03: Vimeo URL válido → Valid Player
- [BC] BV04: URL inválido → Invalid
- [SI] BV05: XSS em video URL → Invalid

**Categories CRUD:**
- [CF] BC01: Criar categoria → Success
- [CF] BC02: Editar categoria → Success
- [FE] BC03: Categoria sem nome → Validation Error
- [CF] BC04: Excluir categoria → Success
- [SI] BC05: SQL Injection no nome → Error

**Comments Moderation:**
- [CF] BCM01: Aprovar comentário → Success
- [CF] BCM02: Rejeitar comentário → Success
- [CF] BCM03: Excluir comentário → Success
- [CF] BCM04: Responder comentário → Success

**Rich Text Editor:**
- [CF] BRT01: Parágrafo simples → Success
- [CF] BRT02: HTML complexo → Success
- [CF] BRT03: Iframe de vídeo → Success

**Security:**
- [SA] Unauthenticated access to /blog/posts → Redirect to login
- [SA] Unauthenticated access to /blog/categories → Redirect to login
- [SA] Unauthenticated access to /blog/comments → Redirect to login

---

## 2.2 CATÁLOGO E2E (Product Management)

**E2E:** `dashboard/tests-e2e/catalog.spec.ts` (ATUALIZADO - 49 cenários)

### 🗺️ Mapa de Cenários E2E (catalog.spec.ts)
**Product Creation:**
- [CF] PC01: Criar produto válido → Success
- [BC] PC02: Preço negativo → Validation Error
- [FE] PC03: Nome vazio → Validation Error
- [FE] PC04: SKU vazio → Validation Error
- [SI] PC05: SQL Injection → Error

**Category Management:**
- [CF] CAT01: Criar categoria → Success
- [CF] CAT02: Editar categoria → Success
- [FE] CAT03: Nome vazio → Validation Error

**Product Variants:**
- [CF] VAR01: Adicionar variante com estoque 50 → Success
- [BC] VAR02: Variante com estoque 0 → Success
- [FE] VAR03: Estoque negativo → Validation Error

**Media Gallery:**
- [CF] MED01: Adicionar mídia → Success

**Product Edit (NOVO):**
- [CF] PE01: Editar título → Success
- [CF] PE02: Editar preço → Success
- [CF] PE03: Editar SKU → Success
- [FE] PE04: Título vazio → Validation Error

**Product Delete (NOVO):**
- [CF] PD01: Confirmar exclusão → Deleted
- [CF] PD02: Cancelar exclusão → Cancelled

**Product Search (NOVO):**
- [CF] PS01: Buscar produto existente → Found
- [BC] PS02: Buscar produto inexistente → Not Found

**Product Filter (NOVO):**
- [CF] PF01: Filtrar sem estoque → Filtered
- [CF] PF02: Filtrar estoque baixo → Filtered
- [CF] PF03: Mostrar todos → All products

---

## 2.3 AUTH DASHBOARD (Security UI)

**Artefato:** `dashboard/src/components/Auth/AdminLoginForm.test.tsx`

### 🕵️ Análise de Vetores de Ataque
- Access Control: Usuário "CUSTOMER" logado não deve ver o menu lateral do Dashboard.
- Data Exposure: Tokens não devem ser salvos em LocalStorage puro (usar HttpOnly se possível ou Secure flags).

#### 🗺️ Mapa de Cenários
- [CF] Login Admin válido redireciona para Dashboard Home
- [SA] Usuário deslogado tenta acessar /admin → Redireciona para /login
- [SA] Usuário com Role incorreta acessa rota protegida → 403 Page

---

# 3. 🛍️ STORE / STOREFRONT (React / Vite)

**Foco:** Experiência do usuário (UX), fluxo de compra, performance percebida e SEO.

## 📊 Cobertura de Testes ( Vitest + RTL)

| Métrica | Status Atual | Meta |
|---------|--------------|------|
| **Total de Testes** | 293 | - |
| **Cobertura de Linha** | 42.1% | 100% |
| **Cobertura de Branch** | 31.4% | 100% |
| **Fluxos Críticos** | 52/52 | 100% |

---

## 3.1 FLUXO DE COMPRA (E-commerce Flow)

**Artefatos:** `store/src/pages/CheckoutPage.test.tsx`, `store/src/services/cartService.test.ts`

### 🕵️ Análise de Fronteiras
- Limites: Quantidade unitária 1-99.
- Resiliência: Timeout na API de Cep (J3Flex/MelhorEnvio).

#### 🗺️ Mapa de Cenários
- [CF] Adicionar produto ao carrinho e ir para Checkout → Success
- [CF] Calcular Frete para CEP válido → Mostra opções
- [BC] Alterar quantidade no checkout atualiza valor total instantaneamente
- [FE] Tentar fechar pedido com produto esgotado → Toast Error

---

## 3.2 AUTENTICAÇÃO CLIENTE (Customer Identity)

**Artefatos:** `store/src/components/AuthModal.test.tsx`, `store/src/services/authService.test.ts`

### 🕵️ Análise de UX e Segurança
- UX: Modal de login deve fechar automaticamente após sucesso.
- Segurança: Manuseio de persistência de sessão em SSR (Next.js context).

#### 🗺️ Mapa de Cenários
- [CF] Login com sucesso → Fecha Modal + Saudação Header
- [BC] Senha "12345" mostra erro de complexidade (mínimo 6)
- [SA] Tentar acessar página "Meus Pedidos" deslogado → Abre Modal Login

---

## 3.3 MONETIZAÇÃO (Google AdSense)

**Foco:** Injeção de scripts, performance (LCP) e UX.
**Referência:** `docs/spec/google-adsense.md`

### 🕵️ Análise de Impacto
- **Performance**: Monitoramento do Largest Contentful Paint (LCP) pós-injeção.
- **UX**: Banner Blindness vs Layout Shift (CLS).

#### 🗺️ Mapa de Cenários
- [CF] Carregar banner entre parágrafos no blog → Render Success
- [BC] Falha no script do Google → Fallback silencioso (no breakage)
- [FI] Timeout no leilão do AdSense → Slot vazio (layout-preserved)
- [SI] Injeção de script malicioso via data-ad-client → 400 Validation

---

## 📊 RESUMO DE INTEGRIDADE GLOBAL

| Projeto | Total Cenários | DDT Compliant | Security Audit | Status |
|---------|----------------|---------------|----------------|--------|
| **Backend** | 2476 | 100% | ✅ | **ESTÁVEL** |
| **Dashboard E2E** | 111 | 100% | ✅ | **ESTÁVEL** |
| **Store E2E** | 293 | 100% | ✅ | **ESTÁVEL** |

---

*Este documento é a Fonte da Verdade de QA. Última atualização: 2026-07-15 (Especs Global).*

**Notas da Sprint 15 (Specs Global Atual):**
- ✅ **Renomeado**: `creator-program.md` → `affiliate-program.md` (alinhado com codebase).
- ✅ **Atualizados**: 14 specs existentes com endpoints reais, RBAC, frontends e regras de negócio.
- ✅ **Criados**: 7 novas specs (auth-user, catalog, cart, orders, shipping, blog, seo).
- ✅ **Total de specs**: 21 documentos cobrindo toda a arquitetura do ecossistema.
- ✅ **Cada spec**: generalista, cobre backend, store e dashboard, com diagramas mermaid.

**Notas da Sprint 14:**
- ✅ **Affiliate Program**: Backend 100% implementado com suporte a comissões e cupons dinâmicos.
- ✅ **Expansão E2E**: Total de 404 cenários cobertos (293 Store + 111 Dashboard).
- ✅ **Segurança**: Auditoria de RBAC concluída para novos endpoints administrativos.
- ✅ **Monetização**: Especificação do Google AdSense integrada ao mapa de testes.
- 📊 **Métricas**: Salto de ~1300 para 2476 testes no backend (+90% crescimento).

**Notas da Sprint 13 (E2E Audit):**
- ✅ Criado `blog.spec.ts` com 26 cenários DDT (Posts, Categories, Comments, Rich Text, Video, Security)
- ✅ Atualizado `catalog.spec.ts` com 23 novos cenários (Edit, Delete, Search, Filter)
- ✅ Todos os testes seguem padrão DDT com interfaces tipadas e matrizes readonly
- ✅ Security tests passando (unauthenticated access blocked)
- ⚠️ Login tests falhando - backend deve estar rodando para E2E completo
- 📊 Total estimado: 49 cenários catalog + 26 cenários blog = 75+ cenários E2E

**Notas da Sprint 12:**
- Todos os 1246 testes do backend passando
- Corrigidas falhas de status HTTP (400 vs 422, 403 vs 401)
- Corrigido schema do banco de dados para profile de teste (H2)
- Cobertura atual: 40.4% linha / 14.9% branch (abaixo das metas - infraestrutura não coberta)
---

## 📝 ATUALIZAÇÃO 2026-04-10 - IMPLEMENTAÇÃO E2E AGENTE 4

**Responsável:** Agente 4 (Assinaturas, Blog & Utilitários)
**Status:** ✅ Tarefa 4.1 Concluída
**Arquivo:** `store/tests-e2e/subscriptions-list.spec.ts`

### Testes Implementados (11 testes)

**Assinaturas - Listagem (7 testes):**
- [CF] SUB-001: Listar assinaturas ativas ✅
- [CF] SUB-002: Detalhes da assinatura ✅
- [CF] SUB-003: Status (ativa/cancelada) ✅
- [BC] SUB-004: Múltiplos ciclos ✅
- [BC] SUB-005: Próxima cobrança ✅
- [FE] SUB-006: Inexistente → 404 ✅
- [SA] SUB-007: De outro → 403 ✅

**Security Tests (2 testes):**
- [SI] XSS injection in subscription ID ✅
- [SD] No sensitive payment data exposed ✅

**Accessibility Tests (2 testes):**
- [CF] Subscription list is keyboard navigable ✅
- [CF] Subscription cards have proper ARIA labels ✅

### Próximos Passos
- [ ] Implementar Tarefa 4.2 - Assinaturas - Checkout (10 testes)
- [ ] Implementar Tarefa 4.3 - Assinaturas - Gerenciamento (9 testes)
- [ ] Implementar Tarefa 4.4 - Blog - Posts (12 testes)
- [ ] Implementar Tarefa 4.5 - Blog - Categorias (5 testes)
- [ ] Implementar Tarefa 4.6 - Newsletter (9 testes)
- [ ] Implementar Tarefa 4.7 - Policies (10 testes)
- [ ] Implementar Tarefa 4.8 - Acessibilidade (10 testes)
- [ ] Implementar Tarefa 4.9 - SEO & Performance (11 testes)

**Total E2E:** 469 → 480 testes (+11)

---

## 📝 ATUALIZAÇÃO 2026-04-10 - IMPLEMENTAÇÃO E2E AGENTE 2

**Responsável:** Agente 2 (Catálogo & Descoberta)
**Status:** ✅ Tarefa 2.1 Concluída
**Arquivo:** `store/tests-e2e/home-page.spec.ts`

### Testes Implementados (15 testes)

**Home Page - Funcionalidades (10 testes):**
- [CF] HOME-001: Carregar featured products ✅
- [CF] HOME-002: Carregar banner promocional ✅
- [CF] HOME-003: Navegação por categorias ✅
- [BC] HOME-004: Produtos em destaque ordenados ✅
- [BC] HOME-005: Promoções com datas válidas ✅
- [FE] HOME-006: Sem produtos em destaque → fallback ✅
- [FI] HOME-007: Timeout API products → skeleton ✅
- [FI] HOME-008: Erro 500 API → error state ✅
- [SI] HOME-009: XSS no título do produto ✅
- [SD] HOME-010: Sem dados sensíveis no HTML ✅

**Accessibility Tests (3 testes):**
- [CF] Home page has proper heading structure ✅
- [CF] Home page main elements are keyboard accessible ✅
- [CF] Home page images have alt attributes ✅

**Performance Tests (2 testes):**
- [CF] Home page loads within acceptable time ✅
- [CF] Featured products section renders quickly ✅

### Próximos Passos
- [ ] Implementar Tarefa 2.2 - Shop/Filtros (15 testes)
- [ ] Implementar Tarefa 2.3 - Product Detail (17 testes)
- [ ] Implementar Tarefa 2.4 - Category Page (8 testes)
- [ ] Implementar Tarefa 2.5 - Search Page (13 testes)
- [ ] Implementar Tarefa 2.6 - Reviews (11 testes)

**Total E2E:** 454 → 469 testes (+15)

---

## 📝 ATUALIZAÇÃO 2026-04-09 - IMPLEMENTAÇÃO E2E AGENTE 1

**Responsável:** Agente 1 (Autenticação & Perfil)  
**Status:** ✅ Tarefa 1.1 Concluída  
**Arquivo:** `store/tests-e2e/auth-authentication.spec.ts`

### Testes Implementados (16 testes)

**Autenticação - Login (14 testes):**
- [CF] AUTH-001: Login com email/senha válidos retorna JWT ✅
- [CF] AUTH-002: Login com Google OAuth retorna JWT ✅
- [FE] AUTH-003: Login com senha incorreta → 401 ✅
- [FE] AUTH-004: Login com email não cadastrado → 401 ✅
- [FE] AUTH-005: Login com conta bloqueada → 403 ✅
- [BC] AUTH-006: Login com senha mínima (6 chars) ✅
- [BC] AUTH-007: Login com senha máxima (128 chars) ✅
- [CF] AUTH-011: Logout invalida token ✅
- [CF] AUTH-012: Refresh token funciona ✅
- [FE] AUTH-013: Token expirado → 401 ✅
- [SA] AUTH-014: Acesso sem token → 401 ✅
- [SI] AUTH-008: XSS no campo de email ✅
- [SI] AUTH-009: SQL Injection no email ✅
- [SI] AUTH-010: Script injection na senha ✅

**Segurança (2 testes adicionais):**
- [SD] AUTH-SD-001: No sensitive data in localStorage ✅
- [SA] AUTH-SA-001: CSRF protection on login ✅

### Próximos Passos
- [ ] Implementar Tarefa 1.2 - Cadastro (Signup)
- [ ] Implementar Tarefa 1.3 - Recuperação de Senha
- [ ] Implementar Tarefa 1.4 - Perfil do Usuário
- [ ] Implementar Tarefa 1.5 - Endereços
- [ ] Implementar Tarefa 1.6 - Cartões Salvos

**Total E2E:** 438 → 454 testes (+16)

