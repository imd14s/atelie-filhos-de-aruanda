# 📋 Dashboard Integration Tests - Task Delegation

**Objetivo:** Corrigir implementação do dashboard para remover mocks dos testes de integração, alinhando com backend API (source of truth).

**Status:** ✅ **CONCLUÍDO** (2026-05-05)

## ✅ Resumo da Execução

Todas as 8 tasks foram concluídas e mergeadas na branch `dev`:

- [x] **TASK 001** - Auth Integration Tests (merge: cb92db8de)
- [x] **TASK 002** - Product Integration Tests (merge: d7d47a5a9)
- [x] **TASK 003** - Order Integration Tests (merge: 4888e00b4)
- [x] **TASK 004** - Affiliate Integration Tests (merge: e28da0f47)
- [x] **TASK 005** - Marketing Integration Tests (merge: 05bcb5e81)
- [x] **TASK 006** - Settings Integration Tests (merge: c8f136b72)
- [x] **TASK 007** - Blog Integration (já implementado na dev)
- [x] **TASK 008** - Remove Mock Files (merge: d763a36a7)

**Branches removidas:** ✅ Todas as branches de task foram deletadas  
**Worktrees removidos:** ✅ Todos os worktrees foram removidos

---

**Referências:**
- Audit Report: `./dashboard/audit-report.md`
- DDT Skill: `./.agents/skills/ddt.md`
- Workflow: `./.agents/workflows/pre.md`
- Backend Tests: `./backend/src/test/java/com/atelie/ecommerce/`

---

## 🎯 Regras Gerais (Obrigatório para todas as tasks)

### Workflow (pre.md)
- ✅ **NUNCA modificar testes** - são fonte de verdade (pre.md:37)
- ✅ **NUNCA modificar backend** - source of truth (pre.md:38)
- ✅ **NUNCA modificar layout/design** - apenas lógica/tratamento de dados
- ✅ **Sempre criar worktree isolado** a partir da branch `dev` (pre.md:13-15)
- ✅ **Sempre usar código em inglês** (pre.md:6)
- ✅ **Sempre usar camelCase** (pre.md:7)
- ✅ **Nomes com 4+ caracteres** (pre.md:8)
- ✅ **Sempre comentar funções** (pre.md:10)

### Padrão DDT (ddt.md)
- ✅ **Testes primeiro** - TDD (ddt.md:5-11)
- ✅ **Testes são fonte da verdade** - implementação corrige para o teste (ddt.md:13-14)
- ✅ **Matrizes tipadas** - DDT estritamente tipado (ddt.md:34)
- ✅ **Security checks** - Injeção, XSS, SQL Injection (ddt.md:23-27)
- ✅ **Error cases** - Resiliência e tratamento de erros (ddt.md:29)

### Hierarquia (pre.md:33)
``
banco de dados > tests backend(API) > backend(API) > tests frontend > projeto frontend
``

---

## 📦 Tasks Independentes

Cada task abaixo pode ser executada por um agente diferente em paralelo.

---

### TASK 001 - Auth Integration Tests

**Descrição:** Corrigir implementação de autenticação para consumir API real do backend sem mocks.

**Arquivos Alvo:**
- `dashboard/src/pages/auth/LoginPage.tsx`
- `dashboard/src/services/AuthService.ts`
- `dashboard/src/context/AuthContext.tsx`
- `dashboard/tests-e2e/auth.spec.ts` (teste - NÃO MODIFICAR)

**Backend Reference:**
- `backend/src/main/java/com/atelie/ecommerce/api/auth/AuthController.java`
- `backend/src/test/java/com/atelie/ecommerce/api/auth/AuthControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/auth/AuthServiceDDTTest.java`

**O que fazer:**
1. Ler `AuthService.ts` atual e identificar chamadas de API
2. Verificar endpoints reais no backend (`/api/auth/login`, `/api/auth/me`, `/api/auth/refresh`, etc.)
3. Corrigir `AuthService.ts` para:
   - Usar endpoints reais do backend
   - Tratar respostas reais (códigos HTTP, headers, cookies)
   - Gerenciar tokens JWT corretamente
   - Tratar erros 401, 403, 422, 500
4. Corrigir `AuthContext.tsx` para:
   - Gerenciar estado de autenticação real
   - Refresh token automático
   - Logout por expiração
5. Corrigir `LoginPage.tsx` para:
   - Feedback visual de erros reais
   - Loading state durante requisição
   - Redirect correto após login

**O que NÃO fazer:**
- ❌ NÃO modificar `auth.spec.ts` (teste é fonte de verdade)
- ❌ NÃO modificar layout/design da LoginPage
- ❌ NÃO criar mocks ou stubs

**Critérios de Aceite:**
- [ ] Login funciona com backend real
- [ ] Token JWT é armazenado e gerenciado corretamente
- [ ] Refresh token automático funciona
- [ ] Logout por expiração funciona
- [ ] Erros de autenticação são tratados corretamente
- [ ] Testes E2E em `auth.spec.ts` passam sem mocks

**Comandos de Validação:**
```bash
# Rodar testes de auth individualmente
cd dashboard
npm test -- auth.spec.ts

# Validar com backend
./scripts/backend.sh
```

**Worktree:** `../task-001-auth-integration`
**Branch:** `fix/dashboard-auth-integration`

---

### TASK 002 - Product Integration Tests

**Descrição:** Corrigir implementação de produtos para consumir API real do backend sem mocks.

**Arquivos Alvo:**
- `dashboard/src/pages/products/ProductForm.tsx`
- `dashboard/src/pages/products/ProductsPage.tsx`
- `dashboard/src/services/ProductService.ts`
- `dashboard/src/services/CategoryService.ts`
- `dashboard/src/components/products/MediaGallery.tsx`
- `dashboard/tests-e2e/catalog.spec.ts` (teste - NÃO MODIFICAR)

**Backend Reference:**
- `backend/src/main/java/com/atelie/ecommerce/api/catalog/product/ProductController.java`
- `backend/src/main/java/com/atelie/ecommerce/api/catalog/category/CategoryController.java`
- `backend/src/test/java/com/atelie/ecommerce/api/catalog/product/ProductControllerDDTTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductServiceDDTTest.java`

**O que fazer:**
1. Ler `ProductService.ts` e `CategoryService.ts` atuais
2. Verificar endpoints reais no backend:
   - `/api/products` (GET, POST)
   - `/api/products/{id}` (GET, PUT, DELETE)
   - `/api/products/{id}/toggle-active` (PATCH)
   - `/api/categories` (GET, POST, PUT, DELETE)
3. Corrigir serviços para:
   - Consumir endpoints reais
   - Tratar respostas paginadas do backend
   - Gerenciar upload de mídia (imagens/vídeos)
   - Tratar erros de validação (422)
4. Corrigir `ProductForm.tsx` para:
   - Carregar dados reais do backend
   - Salvar/alterar via API real
   - Tratar erros de validação do backend
   - Gerenciar variants e mídia corretamente
5. Corrigir `ProductsPage.tsx` para:
   - Listar produtos reais do backend
   - Filtros e busca reais
   - Ações de editar/excluir reais

**O que NÃO fazer:**
- ❌ NÃO modificar `catalog.spec.ts` (teste é fonte de verdade)
- ❌ NÃO modificar layout/design do ProductForm
- ❌ NÃO criar mocks ou stubs

**Critérios de Aceite:**
- [ ] CRUD de produtos funciona com backend real
- [ ] Upload de mídia funciona
- [ ] Variants de produtos funcionam
- [ ] Categorias funcionam (incluindo criação on-the-fly)
- [ ] Filtros e busca funcionam
- [ ] Testes E2E em `catalog.spec.ts` passam sem mocks

**Comandos de Validação:**
```bash
cd dashboard
npm test -- catalog.spec.ts
./scripts/backend.sh
```

**Worktree:** `../task-002-product-integration`
**Branch:** `fix/dashboard-product-integration`

---

### TASK 003 - Order Integration Tests

**Descrição:** Corrigir implementação de pedidos para consumir API real do backend sem mocks.

**Arquivos Alvo:**
- `dashboard/src/pages/orders/OrdersPage.tsx`
- `dashboard/src/pages/orders/OrderDetailModal.tsx`
- `dashboard/src/services/OrderService.ts`
- `dashboard/tests-e2e/orders.spec.ts` (teste - NÃO MODIFICAR)

**Backend Reference:**
- `backend/src/main/java/com/atelie/ecommerce/api/order/OrderController.java`
- `backend/src/main/java/com/atelie/ecommerce/api/order/AdminOrderController.java`
- `backend/src/test/java/com/atelie/ecommerce/api/order/OrderControllerIntegrationTest.java`

**O que fazer:**
1. Ler `OrderService.ts` atual
2. Verificar endpoints reais no backend:
   - `/api/orders` (GET)
   - `/api/orders/{id}` (GET)
   - `/api/orders/{id}/status` (PATCH)
   - `/api/admin/orders` (GET com filtros)
   - `/api/admin/orders/{id}/cancel` (POST)
   - `/api/admin/orders/{id}/refund` (POST)
3. Corrigir `OrderService.ts` para:
   - Consumir endpoints reais
   - Tratar status transitions reais
   - Gerenciar estornos e cancelamentos
4. Corrigir `OrdersPage.tsx` para:
   - Listar pedidos reais
   - Filtros e busca reais
   - Ações de status reais
5. Corrigir `OrderDetailModal.tsx` para:
   - Exibir detalhes reais do pedido
   - Ações de edição reais
   - Cancelamento com motivo real

**O que NÃO fazer:**
- ❌ NÃO modificar `orders.spec.ts` (teste é fonte de verdade)
- ❌ NÃO modificar layout/design
- ❌ NÃO criar mocks ou stubs

**Critérios de Aceite:**
- [ ] Listagem de pedidos funciona
- [ ] Detalhes do pedido funcionam
- [ ] Transições de status funcionam
- [ ] Cancelamento com motivo funciona
- [ ] Reembolso funciona
- [ ] Testes E2E em `orders.spec.ts` passam sem mocks

**Comandos de Validação:**
```bash
cd dashboard
npm test -- orders.spec.ts
./scripts/backend.sh
```

**Worktree:** `../task-003-order-integration`
**Branch:** `fix/dashboard-order-integration`

---

### TASK 004 - Affiliate Integration Tests

**Descrição:** Corrigir implementação de afiliados para consumir API real do backend sem mocks.

**Arquivos Alvo:**
- `dashboard/src/pages/affiliates/AffiliatesPage.tsx`
- `dashboard/src/components/affiliates/AffiliateList.tsx`
- `dashboard/src/components/affiliates/AffiliateApprovalModal.tsx`
- `dashboard/src/services/affiliateAdminService.ts`
- `dashboard/src/services/affiliateService.ts`
- `dashboard/tests-e2e/affiliates.spec.ts` (teste - NÃO MODIFICAR)

**Backend Reference:**
- `backend/src/main/java/com/atelie/ecommerce/api/affiliate/AffiliateController.java`
- `backend/src/main/java/com/atelie/ecommerce/api/affiliate/AdminAffiliateController.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/affiliate/impl/AffiliateServiceDDTTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/affiliate/impl/AffiliateCommissionServiceDDTTest.java`

**O que fazer:**
1. Ler serviços de afiliados atuais
2. Verificar endpoints reais no backend:
   - `/api/affiliates` (GET/POST)
   - `/api/affiliates/{id}/approve` (POST)
   - `/api/affiliates/{id}/reject` (POST)
   - `/api/affiliates/{id}/suspend` (POST)
   - `/api/affiliates/{id}/reinstate` (POST)
   - `/api/affiliates/metrics` (GET)
   - `/api/affiliates/coupon` (POST)
3. Corrigir serviços para consumir API real
4. Corrigir componentes para:
   - Listar afiliados reais
   - Aprovar/rejeitar/suspender reais
   - Métricas reais
   - Cupons reais

**O que NÃO fazer:**
- ❌ NÃO modificar `affiliates.spec.ts` (teste é fonte de verdade)
- ❌ NÃO modificar layout/design
- ❌ NÃO criar mocks ou stubs

**Critérios de Aceite:**
- [ ] Listagem de afiliados funciona
- [ ] Aprovação/rejeição funciona
- [ ] Suspensão/reativação funciona
- [ ] Métricas funcionam
- [ ] Cupons funcionam
- [ ] Testes E2E em `affiliates.spec.ts` passam sem mocks

**Comandos de Validação:**
```bash
cd dashboard
npm test -- affiliates.spec.ts
./scripts/backend.sh
```

**Worktree:** `../task-004-affiliate-integration`
**Branch:** `fix/dashboard-affiliate-integration`

---

### TASK 005 - Marketing & Email Integration Tests

**Descrição:** Corrigir implementação de marketing (email, campanhas, cupons) para consumir API real.

**Arquivos Alvo:**
- `dashboard/src/pages/marketing/MarketingEmailPage.tsx`
- `dashboard/src/pages/marketing/CouponPage.tsx`
- `dashboard/src/services/MarketingService.ts`
- `dashboard/src/services/CouponService.ts`
- `dashboard/tests-e2e/marketing-email.spec.ts` (teste - NÃO MODIFICAR)
- `dashboard/tests-e2e/marketing-content.spec.ts` (teste - NÃO MODIFICAR)

**Backend Reference:**
- `backend/src/main/java/com/atelie/ecommerce/api/marketing/MarketingController.java`
- `backend/src/main/java/com/atelie/ecommerce/api/coupon/CouponController.java`

**O que fazer:**
1. Ler serviços de marketing atuais
2. Verificar endpoints reais no backend
3. Corrigir serviços para consumir API real
4. Corrigir componentes para:
   - Envio de emails real
   - Campanhas reais
   - Cupons reais
   - Filas de email reais

**O que NÃO fazer:**
- ❌ NÃO modificar testes (são fonte de verdade)
- ❌ NÃO modificar layout/design
- ❌ NÃO criar mocks ou stubs

**Critérios de Aceite:**
- [ ] Envio de emails funciona
- [ ] Campanhas funcionam
- [ ] Cupons funcionam
- [ ] Fila de emails funciona
- [ ] Testes E2E passam sem mocks

**Comandos de Validação:**
```bash
cd dashboard
npm test -- marketing-email.spec.ts
npm test -- marketing-content.spec.ts
./scripts/backend.sh
```

**Worktree:** `../task-005-marketing-integration`
**Branch:** `fix/dashboard-marketing-integration`

---

### TASK 006 - Settings & Config Integration Tests

**Descrição:** Corrigir implementação de configurações para consumir API real.

**Arquivos Alvo:**
- `dashboard/src/pages/settings/ShippingPage.tsx`
- `dashboard/src/pages/settings/PaymentPage.tsx`
- `dashboard/src/pages/settings/TeamPage.tsx`
- `dashboard/src/services/ConfigService.ts`
- `dashboard/src/services/ShippingService.ts`
- `dashboard/src/services/PaymentService.ts`
- `dashboard/tests-e2e/settings-pages.spec.ts` (teste - NÃO MODIFICAR)

**Backend Reference:**
- `backend/src/main/java/com/atelie/ecommerce/api/config/ConfigController.java`
- `backend/src/main/java/com/atelie/ecommerce/api/shipping/ShippingController.java`
- `backend/src/main/java/com/atelie/ecommerce/api/payment/PaymentController.java`

**O que fazer:**
1. Ler serviços de configuração atuais
2. Verificar endpoints reais no backend
3. Corrigir serviços para consumir API real
4. Corrigir componentes para:
   - Configurações de frete reais
   - Configurações de pagamento reais
   - Gerenciamento de equipe real

**O que NÃO fazer:**
- ❌ NÃO modificar testes (são fonte de verdade)
- ❌ NÃO modificar layout/design
- ❌ NÃO criar mocks ou stubs

**Critérios de Aceite:**
- [ ] Configurações de frete funcionam
- [ ] Configurações de pagamento funcionam
- [ ] Gerenciamento de equipe funciona
- [ ] Testes E2E passam sem mocks

**Comandos de Validação:**
```bash
cd dashboard
npm test -- settings-pages.spec.ts
./scripts/backend.sh
```

**Worktree:** `../task-006-settings-integration`
**Branch:** `fix/dashboard-settings-integration`

---

### TASK 007 - Blog Integration Tests

**Descrição:** Corrigir implementação do blog para consumir API real.

**Arquivos Alvo:**
- `dashboard/src/pages/blog/BlogPostForm.tsx`
- `dashboard/src/pages/blog/BlogCategoryForm.tsx`
- `dashboard/src/services/BlogService.ts`
- `dashboard/tests-e2e/blog.spec.ts` (teste - NÃO MODIFICAR)

**Backend Reference:**
- `backend/src/main/java/com/atelie/ecommerce/api/blog/BlogController.java`
- `backend/src/main/java/com/atelie/ecommerce/api/blog/BlogCategoryController.java`

**O que fazer:**
1. Ler `BlogService.ts` atual
2. Verificar endpoints reais no backend:
   - `/api/admin/blog/posts` (GET, POST, PUT, DELETE)
   - `/api/admin/blog/categories` (GET, POST, PUT, DELETE)
   - `/api/admin/blog/comments` (GET, PUT, DELETE)
3. Corrigir `BlogService.ts` para consumir API real
4. Corrigir componentes para:
   - CRUD de posts real
   - CRUD de categorias real
   - CRUD de comentários real

**O que NÃO fazer:**
- ❌ NÃO modificar `blog.spec.ts` (teste é fonte de verdade)
- ❌ NÃO modificar layout/design
- ❌ NÃO criar mocks ou stubs

**Critérios de Aceite:**
- [ ] CRUD de posts funciona
- [ ] CRUD de categorias funciona
- [ ] CRUD de comentários funciona
- [ ] Testes E2E em `blog.spec.ts` passam sem mocks

**Comandos de Validação:**
```bash
cd dashboard
npm test -- blog.spec.ts
./scripts/backend.sh
```

**Worktree:** `../task-007-blog-integration`
**Branch:** `fix/dashboard-blog-integration`

---

### TASK 008 - Remove Mock Files

**Descrição:** Remover arquivos de mocks e helpers que usam mocks.

**Arquivos Alvo:**
- `dashboard/tests-e2e/mocks.ts` (REMOVER)
- `dashboard/tests-e2e/auth-helpers.ts` (REMOVER ou CORRIGIR)

**O que fazer:**
1. **NÃO REMOVER AINDA** - Aguardar todas as tasks de correção concluídas
2. Após todas as tasks (001-007) concluídas:
   - Verificar que nenhum teste usa mais os mocks
   - Remover `mocks.ts`
   - Remover ou corrigir `auth-helpers.ts` para usar login real
3. Atualizar imports nos testes

**Critérios de Aceite:**
- [ ] Nenhum teste usa `mockLogin` ou `setupApiMocks`
- [ ] Arquivo `mocks.ts` removido
- [ ] Arquivo `auth-helpers.ts` removido ou corrigido
- [ ] Todos os testes E2E passam sem mocks

**Comandos de Validação:**
```bash
cd dashboard
npm test
./scripts/backend.sh
```

**Worktree:** `../task-008-remove-mocks`
**Branch:** `fix/dashboard-remove-mocks`

**Dependências:**
- ⚠️ Esta task depende de todas as tasks 001-007 concluídas
- ⚠️ NÃO executar até que todas as outras tasks estejam validadas

---

## 📊 Coordenação entre Agents

### Como Executar em Paralelo

Cada task (001-007) é independente e pode ser executada por um agente diferente:

```bash
# Agente 1 - Auth
git worktree add ../task-001-auth-integration dev
cd ../task-001-auth-integration
git checkout -b fix/dashboard-auth-integration
# Implementar correções...

# Agente 2 - Products
git worktree add ../task-002-product-integration dev
cd ../task-002-product-integration
git checkout -b fix/dashboard-product-integration
# Implementar correções...

# ... (repetir para tasks 003-007)
```

### Validação Final

Após todas as tasks 001-007 concluídas:

```bash
# Task 008 - Remover mocks
git worktree add ../task-008-remove-mocks dev
cd ../task-008-remove-mocks
git checkout -b fix/dashboard-remove-mocks
# Remover mocks.ts e auth-helpers.ts
# Validar todos os testes
```

---

## 📝 Checklist Geral (Todas as Tasks)

### Antes de Iniciar
- [ ] Ler `audit-report.md`
- [ ] Ler `ddt.md`
- [ ] Ler `pre.md`
- [ ] Criar worktree isolado
- [ ] Criar branch a partir de `dev`

### Durante Implementação
- [ ] NÃO modificar testes (fonte de verdade)
- [ ] NÃO modificar backend (source of truth)
- [ ] NÃO modificar layout/design
- [ ] Apenas corrigir lógica/tratamento de dados
- [ ] Usar código em inglês
- [ ] Usar camelCase
- [ ] Nomes com 4+ caracteres
- [ ] Comentar funções

### Validação
- [ ] Rodar testes individualmente
- [ ] Todos os testes passam
- [ ] Rodar script do projeto (backend.sh)
- [ ] Nenhuma regressão

### Finalização
- [ ] Documentar no MEMORIA.md
- [ ] Aguardar aprovação do merge
- [ ] Após merge: remover worktree
- [ ] Após merge: deletar branch

---

## 🚀 Como Iniciar uma Task

1. **Escolha uma task** (001-007)
2. **Crie worktree:**
   ```bash
   git worktree add ../task-XXX-nome-da-task dev
   ```
3. **Mude para worktree:**
   ```bash
   cd ../task-XXX-nome-da-task
   ```
4. **Crie branch:**
   ```bash
   git checkout -b fix/dashboard-XXX-integration
   ```
5. **Implemente correções** conforme descrição da task
6. **Valide testes:**
   ```bash
   npm test -- nome-do-teste.spec.ts
   ./scripts/backend.sh
   ```
7. **Documente no MEMORIA.md**
8. **Aguarde aprovação** para merge
9. **Após merge:**
   ```bash
   git worktree remove ../task-XXX-nome-da-task
   git branch -d fix/dashboard-XXX-integration
   ```

---

**Importante:** Task 008 (remover mocks) SÓ deve ser executada após todas as tasks 001-007 estarem concluídas e validadas.
