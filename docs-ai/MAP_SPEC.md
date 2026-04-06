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
| **Total de Testes DDT** | 1246 | - |
| **Cobertura de Linha** | 40.4% | 90% |
| **Cobertura de Branch** | 14.9% | 85% |
| **Testes Passando** | 1246/1246 | 100% |
| **Última Execução** | 06/04/2026 | - |

---

## 1.1 AUTENTICAÇÃO E AUTORIZAÇÃO (Identity Layer)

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

# 2. 📊 DASHBOARD ADMIN (React / Vite)

**Foco:** Interface administrativa, gestão de conteúdo, auditoria e RBAC visual.

## 📊 Cobertura de Testes (Vitest)

| Métrica | Status Atual | Meta |
|---------|--------------|------|
| **Total de Testes** | 18 | - |
| **Cobertura de Linha** | 32.1% | 70% |
| **Cobertura de Branch** | 25.4% | 60% |
| **Componentes Críticos** | 15/45 | 100% |

---

## 2.1 BLOG GESTÃO (Content Management)

**Artefato:** `dashboard-admin/src/pages/blog/__tests__/BlogCategoryFlow.test.tsx`

### 🕵️ Análise de Fronteiras e Mutações
- Limites: Profundidade de categorias (max 5), tamanho do título do post.
- Mutação: Alterar ordem de exibição deve persistir no banco e refletir na UI.

#### 🗺️ Mapa de Cenários
- [CF] Criar Categoria Pai e Sub-categoria → Success
- [CF] Adicionar Video Youtube em Post de Blog (DDT) → Valid Player
- [BC] Categoria cíclica (Pai aponta para si mesmo) → Error 400
- [FE] Salvar post sem conteúdo → Validar UI Feedback

---

## 2.2 AUTH DASHBOARD (Security UI)

**Artefato:** `dashboard-admin/src/components/Auth/AdminLoginForm.test.tsx`

### 🕵️ Análise de Vetores de Ataque
- Access Control: Usuário "CUSTOMER" logado não deve ver o menu lateral do Dashboard.
- Data Exposure: Tokens não devem ser salvos em LocalStorage puro (usar HttpOnly se possível ou Secure flags).

#### 🗺️ Mapa de Cenários
- [CF] Login Admin válido redireciona para Dashboard Home
- [SA] Usuário deslogado tenta acessar /admin → Redireciona para /login
- [SA] Usuário com Role incorreta acessa rota protegida → 403 Page

---

# 3. 🛍️ LOJA / STOREFRONT (React / Vite)

**Foco:** Experiência do usuário (UX), fluxo de compra, performance percebida e SEO.

## 📊 Cobertura de Testes ( Vitest + RTL)

| Métrica | Status Atual | Meta |
|---------|--------------|------|
| **Total de Testes** | 19 | - |
| **Cobertura de Linha** | 38.7% | 75% |
| **Cobertura de Branch** | 28.9% | 65% |
| **Fluxos Críticos** | 18/52 | 100% |

---

## 3.1 FLUXO DE COMPRA (E-commerce Flow)

**Artefatos:** `frontend/src/pages/CheckoutPage.test.tsx`, `frontend/src/services/cartService.test.ts`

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

**Artefatos:** `frontend/src/components/AuthModal.test.tsx`, `frontend/src/services/authService.test.ts`

### 🕵️ Análise de UX e Segurança
- UX: Modal de login deve fechar automaticamente após sucesso.
- Segurança: Manuseio de persistência de sessão em SSR (Next.js context).

#### 🗺️ Mapa de Cenários
- [CF] Login com sucesso → Fecha Modal + Saudação Header
- [BC] Senha "12345" mostra erro de complexidade (mínimo 6)
- [SA] Tentar acessar página "Meus Pedidos" deslogado → Abre Modal Login

---

## 📊 RESUMO DE INTEGRIDADE GLOBAL

| Projeto | Total Cenários | DDT Compliant | Security Audit | Status |
|---------|----------------|---------------|----------------|--------|
| **Backend** | 1246 | 100% | ✅ | **ESTÁVEL** |
| **Dashboard** | 18 | 40% | ⚠️ | **EM EXPANSÃO** |
| **Loja** | 19 | 45% | ⚠️ | **EM EXPANSÃO** |

---

*Este documento é a Fonte da Verdade de QA. Última atualização: 2026-04-06 (Sprint 12).*

**Notas da Sprint 12:**
- Todos os 1246 testes do backend passando
- Corrigidas falhas de status HTTP (400 vs 422, 403 vs 401)
- Corrigido schema do banco de dados para profile de teste (H2)
- Cobertura atual: 40.4% linha / 14.9% branch (abaixo das metas - infraestrutura não coberta)