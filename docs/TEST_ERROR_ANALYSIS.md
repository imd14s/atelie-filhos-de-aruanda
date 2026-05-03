# Relatório de Investigação de Erros - Dashboard Tests

## 📋 Resumo Executivo

**Data da Análise:** 2026-05-03  
**Analista:** AI Tech Lead  
**Status:** 🔴 Crítico - 2 bugs bloqueadores identificados

### Principais Descobertas

1. **2 Bugs Críticos no Dashboard** identificados:
   - SetupWizard: Variável `i` não definida (linha 63)
   - OrdersList: Placeholder não corresponde ao teste

2. **1 Feature em Falta**: Filtro por data no Audit Log

3. **1 Ajuste de Teste**: Seletor de heading no Email Queue

4. **1 Melhoria de UX**: Empty state no Favorites Ranking

### Impacto nos Testes

| Categoria | Status | Testes Afetados | Impacto |
|-----------|--------|-----------------|---------|
| Setup Wizard | 🔴 BLOQUEADO | 13 testes | Impede fluxo completo |
| Order Search/Filters | 🔴 BLOQUEADO | 39 testes | Impede validação de pedidos |
| Audit Log | 🟡 Parcial | 3 testes | Feature faltante |
| Email Queue | 🟡 Parcial | 3 testes | Ajuste de teste |
| Favorites | 🟢 Melhoria | 3 testes | UX enhancement |

### Recomendação Imediata

**Ação Prioritária:** Criar worktree `fix/setup-wizard-bug` e corrigir variável `i` em SetupWizard.tsx:63

**Tempo Estimado para Correção:** 2-3 horas  
**Tempo Estimado para Validação:** 1 hora  
**Risco:** Baixo (correção pontual de variável)

---

## Visão Geral
Este documento lista todos os erros relatados nos testes do dashboard, categorizados por tipo de problema e com tarefas específicas para correção.

**Data da Análise:** 2026-05-03
**Total de Testes:** 475 testes
**Testes Falhando:** ~76 testes
**Taxa de Sucesso:** ~84%

## Estatísticas de Falhas

| Categoria | Quantidade | Porcentagem |
|-----------|------------|-------------|
| Setup Wizard (SW01-SW11) | 11 | 2.3% |
| Order Search (S01-S06) | 18 | 3.8% |
| Order Filters (F01-F07) | 21 | 4.4% |
| Email Queue (EQ01) | 3 | 0.6% |
| Audit Date (AUD07) | 3 | 0.6% |
| Favorites Search (FRS02) | 3 | 0.6% |
| Outros (timing/retry) | 17 | 3.6% |

---

## Lista Completa de Testes Falhando

### Bloqueio Crítico: Setup Wizard (11 testes - 100% falha)
**Arquivo:** `dashboard/tests-e2e/setup.spec.ts`
**Testes Afetados:**
- SW01: Complete setup with valid store name
- SW02: Complete setup with full data
- SW03: Setup with minimum valid name (3 chars)
- SW04: Setup with very long name
- SW05: Setup with empty store name
- SW06: Setup with only spaces in name
- SW07: SQL Injection attempt in name field
- SW08: XSS attempt in name field
- SW09: HTML tags in description field
- SW10: Navigate to step 2 with valid data
- SW11: Step 2 with empty city
- SW12: Verify step indicator visibility
- SW13: Back button functionality on step 2

**Status:** 🔴 BLOQUEADOR - Impede todos os testes de setup
**Causa:** Bug no código `i is not defined` (SetupWizard.tsx:63)
**Solução:** Corrigir variável `i` para `index`

### Bloqueio Crítico: Order Search & Filters (39 testes - 100% falha)
**Arquivo:** `dashboard/tests-e2e/orders.spec.ts`
**Testes Afetados:**
- S01: Search by valid order ID (3 retries = 3 falhas)
- S02: Search by non-existent order ID
- S04: SQL Injection attempt in search
- S05: Search by customer name
- S06: XSS attempt in search field
- F01: Filter by status = PENDING
- F02: Filter by status = PAID
- F03: Filter by status = SHIPPED
- F04: Filter by status = DELIVERED
- F05: Filter by status = CANCELED
- F06: Filter by date = 2024-01-01
- F07: Filter by customer = João Silva

**Status:** 🔴 BLOQUEADOR - Todos os testes de order falham
**Causa:** Placeholder não corresponde: `input[placeholder*="Buscar por ID"]` vs `"Buscar por pedido ou cliente..."`
**Solução:** Alterar placeholder para incluir "ID"

### Falhas de Implementação Dashboard

#### Email Queue Monitoring (3 falhas)
**Arquivo:** `dashboard/tests-e2e/marketing-email.spec.ts:142`
**Teste:** EQ01: View email queue list
**Causa:** Seletor de heading não corresponde
**Solução:** Ajustar seletor ou texto do H1

#### Audit Log Date Filter (3 falhas)
**Arquivo:** `dashboard/tests-e2e/audit.spec.ts:196`
**Teste:** AUD07: Filter by date range (start date)
**Causa:** Funcionalidade não implementada
**Solução:** Implementar filtro por data no UI e API

#### Favorite Ranking Search (3 falhas)
**Arquivo:** `dashboard/tests-e2e/favorites-ranking.spec.ts:193`
**Teste:** FRS02: Search for non-existing product
**Causa:** Timeout na busca por produto inexistente
**Solução:** Revisar lógica de empty state

### Falhas Intermitentes (passaram no retry)

Estes testes falham na primeira tentativa mas passam nos retries, indicando problemas de timing:

#### Affiliate Metrics (1 falha inicial)
- AFL26: Metrics display correct values (not NaN)
- **Causa:** Carregamento assíncrono de métricas
- **Solução:** Adicionar loading state e wait conditions

#### Audit Date Range (1 falha inicial)
- AUD07: Filter by date range (retry #1 passed)
- **Causa:** Timing na resposta da API

#### Mercado Pago Config (1 falha inicial)
- MP04: Invalid format credentials
- **Causa:** Carregamento do provedor de configuração

#### CRM Review Metrics (1 falha inicial)
- CRM02: View review metrics
- **Causa:** Dados de review podem não estar prontos

#### Email Queue Monitoring (2 falhas iniciais)
- EQ01: View email queue list (retry #1 e #2 falharam)
- **Causa:** Página pode não estar carregando corretamente

### Testes Removidos/Não Implementados

Conforme relatado no `erros.md`, os seguintes testes estão marcados com `-` (não executados):

**Abandoned Cart Validation (5 testes):**
- ACVAL01: Trigger with zero delay should be rejected
- ACVAL02: Trigger with negative delay should be rejected
- ACVAL03: Trigger with very long delay should work
- ACVAL04: Empty subject should show warning
- ACVAL05: Subject with only spaces should show warning

**Affiliate Security (2 testes):**
- AFL14: SQL Injection attempt in name field
- AFL15: XSS attempt in name field

**Audit Access (1 teste):**
- AuditLogAccess: Access audit log page without permission should be denied

**RBAC (2 testes):**
- RBAC04: Customer tries to access dashboard
- MDL01, MDL02: MultiDeviceLogout tests

**Fiscal Integration (18 testes - FSC01-FSC19):**
- Todos os testes de integração fiscal removidos

**Favorite Security (3 testes):**
- FRSEC01: XSS injection in search field
- FRSEC02: SQL injection in search field
- FRSEC03: HTML injection in search field

**Email Campaign (1 teste):**
- Email Campaign tests need manual review

**Staff Notifications (2 testes):**
- SNC01: Enable ORDER_PLACED notification
- SNC04: Non-admin trying to access page

---

## 1. Erros de Teste (Test Issues)

### 1.1 EQ01: Email Queue Monitoring
**Arquivo:** `dashboard/tests-e2e/marketing-email.spec.ts:149`
**Erro:** Teste não encontra o título correto
**Causa:** Seletor `getByRole('heading', { name: /Fila de E-mails/i })` não corresponde ao H1 exato "Fila de E-mails"

**Tarefas:**
- [ ] [AGENTE TESTE] Corrigir seletor na linha 149 para usar texto exato: `getByText('Fila de E-mails', { exact: true })`
- [ ] [AGENTE TESTE] Validar padrão de seleção de cabeçalhos em todos os testes
- [ ] [AGENTE TESTE] Adicionar data-testid nos elementos críticos de teste

---

## 2. Erros de Implementação Dashboard

### 2.1 S01, S02, S04, S05: Order Search Placeholder
**Arquivo:** `dashboard/src/pages/orders/OrdersList.tsx:189`
**Erro:** Placeholder não corresponde ao esperado pelos testes
**Atual:** `"Buscar por pedido ou cliente..."`
**Esperado:** Deve incluir "ID" para corresponder `input[placeholder*="Buscar por ID"]`

**Tarefas:**
- [ ] [AGENTE DASHBOARD] Alterar placeholder para: `"Buscar por ID do pedido ou cliente..."`
- [ ] [AGENTE DASHBOARD] Revisar todos os inputs de busca para padronização
- [ ] [AGENTE TESTE] Atualizar testes para usar placeholder correto

### 2.2 SW01-SW11: SetupWizard Bug - Variável indefinida
**Arquivo:** `dashboard/src/pages/setup/SetupWizard.tsx:61-63`
**Erro:** `i is not defined` - Variável `i` usada no lugar de `index`
**Código Problemático:**
```tsx
{step > i ? <Check size={20} /> : i}
```

**Tarefas:**
- [ ] [AGENTE DASHBOARD] Corrigir linha 63: mudar `i` para `index`
- [ ] [AGENTE DASHBOARD] Revisar todo o arquivo por variáveis mal nomeadas
- [ ] [AGENTE DASHBOARD] Adicionar lint rule para prevenir variáveis de uma letra
- [ ] [AGENTE TESTE] Re-executar todos os testes do SetupWizard

### 2.3 FRS02: Favorite Ranking Empty State
**Arquivo:** `dashboard/src/pages/marketing/ProductFavoritesRanking.tsx`
**Erro:** Busca por produto inexistente não exibe empty state corretamente
**Problema:** Lógica de filtro pode não estar atualizando o estado vazio

**Tarefas:**
- [ ] [AGENTE DASHBOARD] Revisar lógica de filtro `searchTerm` (linhas 64-65)
- [ ] [AGENTE DASHBOARD] Garantir que empty state seja exibido quando `filteredProducts.length === 0`
- [ ] [AGENTE DASHBOARD] Adicionar tratamento para busca vazia
- [ ] [AGENTE TESTE] Validar empty state em todos os cenários

---

## 3. Falta de Implementação Dashboard

### 3.1 AUD07: Audit Log Date Filter
**Arquivo:** `dashboard/src/pages/settings/AuditLogPage.tsx`
**Erro:** Filtro por data não implementado
**Status Atual:** Apenas filtro por `action` implementado

**Tarefas:**
- [ ] [AGENTE DASHBOARD] Adicionar input de data range no UI (componente `DatePicker`)
- [ ] [AGENTE DASHBOARD] Implementar estado para `startDate` e `endDate`
- [ ] [AGENTE DASHBOARD] Adicionar parâmetros de data na chamada `AuditService.getAll()`
- [ ] [AGENTE DASHBOARD] Validar formato de data (YYYY-MM-DD)
- [ ] [AGENTE BACKEND] Criar endpoint ou parâmetros para filtro por data em `AuditService`
- [ ] [AGENTE TESTE] Criar testes para validação de filtro por data

---

## 4. Backend Não Atende (Missing Backend Support)

### 4.1 AUD07: Audit Date Range API
**Arquivo Backend:** `backend/src/main/java/com/atelie/ecommerce/service/AuditService.java`
**Erro:** Endpoint não suporta filtro por data

**Tarefas:**
- [ ] [AGENTE BACKEND] Adicionar parâmetros `startDate` e `endDate` no método `getAll()`
- [ ] [AGENTE BACKEND] Implementar query com filtro de data no repositório
- [ ] [AGENTE BACKEND] Adicionar validação de formato de data
- [ ] [AGENTE BACKEND] Criar testes de integração para filtro de data
- [ ] [AGENTE DASHBOARD] Consumir novo endpoint com filtros

---

## 5. Problemas de Timing/Backend Data

### 5.1 CRM02: Review Metrics
**Arquivo:** `dashboard/src/pages/crm/MessagesPage.tsx`
**Erro:** Métricas de review demoram para carregar
**Causa Provável:** API de reviews pode estar lenta ou sem dados iniciais

**Tarefas:**
- [ ] [AGENTE BACKEND] Otimizar query de métricas de reviews
- [ ] [AGENTE BACKEND] Garantir dados de seed para testes
- [ ] [AGENTE DASHBOARD] Implementar loading state para métricas
- [ ] [AGENTE TESTE] Aumentar timeout ou adicionar wait para métricas

### 5.2 AFL26: Affiliate Metrics
**Arquivo:** `dashboard/src/pages/affiliates/AffiliatesPage.tsx`
**Erro:** Métricas de afiliados com NaN na carga inicial
**Causa:** Cálculo de métricas antes dos dados estarem prontos

**Tarefas:**
- [ ] [AGENTE DASHBOARD] Adicionar verificação de dados nulos/undefined
- [ ] [AGENTE DASHBOARD] Implementar loading state para métricas
- [ ] [AGENTE BACKEND] Garantir que API retorne zeros ao invés de null
- [ ] [AGENTE TESTE] Ajustar wait para carregamento de métricas

### 5.3 MP04: Mercado Pago Config
**Arquivo:** `dashboard/src/pages/settings/PaymentPage.tsx`
**Erro:** Carregamento de configuração demora
**Causa:** Provider configuration pode estar lenta

**Tarefas:**
- [ ] [AGENTE DASHBOARD] Melhorar loading state do PaymentPage
- [ ] [AGENTE BACKEND] Otimizar query de configurações de pagamento
- [ ] [AGENTE TESTE] Ajustar timeout para carregamento de configs

---

## 6. Testes Removidos/Não Implementados

Os seguintes testes foram identificados como removidos ou não implementados no arquivo `erros.md`:

- AFL14: SQL Injection attempt in name field
- AFL15: XSS attempt in name field
- ACVAL01-05: Validações de trigger de carrinho
- FSC*: Fiscal integration tests (série completa)
- FRSEC01-03: Security tests em favorites
- SNC01, SNC04: Staff notification tests
- Email Campaign tests (linha 245)

**Tarefas:**
- [ ] [LIDER TECNICO] Revisar se estes testes devem ser reativados
- [ ] [LIDER TECNICO] Documentar motivo da remoção
- [ ] [LIDER TECNICO] Atualizar documentação de escopo de testes

---

## Resumo de Tarefas por Agente

### Agente Dashboard (Frontend)
1. Corrigir placeholder em `OrdersList.tsx:189`
2. Corrigir bug `i is not defined` em `SetupWizard.tsx:63`
3. Implementar filtro por data em `AuditLogPage.tsx`
4. Revisar empty state em `ProductFavoritesRanking.tsx`
5. Adicionar loading states nas páginas de métricas

### Agente Backend
1. Implementar filtro por data em `AuditService.getAll()`
2. Otimizar queries de métricas (CRM, Affiliate)
3. Garantir dados de seed para testes
4. Validar formato de datas nas APIs

### Agente Testes
1. Corrigir seletor em `marketing-email.spec.ts:149`
2. Revisar todos os seletores de placeholder
3. Ajustar timeouts para carregamento de métricas
4. Adicionar data-testid em elementos críticos

### Líder Técnico
1. Revisar testes removidos/não implementados
2. Priorizar correções críticas (SetupWizard bug)
3. Autorizar merge das correções

---

## Próximos Passos

1. **Crítico:** Corrigir bug do SetupWizard (impede todos os testes de setup)
2. **Alto:** Implementar filtro de data no Audit Log
3. **Médio:** Ajustar placeholders e seletores de teste
4. **Baixo:** Otimizações de performance e timing

**Worktrees a criar:**
- `fix/setup-wizard-bug`
- `fix/orders-search-placeholder`
- `feat/audit-date-filter`
- `fix/email-queue-test-selector`
- `fix/favorites-empty-state`

---

## Plano de Ação Detalhado por Worktree

### Worktree 1: fix/setup-wizard-bug
**Branch:** `dev` → `fix/setup-wizard-bug`
**Prioridade:** 🔴 CRÍTICA
**Arquivos:** `dashboard/src/pages/setup/SetupWizard.tsx`

**Tarefas:**
```bash
# 1. Criar worktree
git worktree add ../fix-setup-wizard-bug dev
cd ../fix-setup-wizard-bug
git checkout -b fix/setup-wizard-bug

# 2. Corrigir bug na linha 63
# Substituir: {step > i ? <Check size={20} /> : i}
# Por: {step > index ? <Check size={20} /> : index}

# 3. Validar correção
npm run test -- setup.spec.ts

# 4. Remover worktree após merge
git worktree remove ../fix-setup-wizard-bug
git branch -D fix/setup-wizard-bug
```

**Critério de Sucesso:** Todos os 13 testes de setup passam

---

### Worktree 2: fix/orders-search-placeholder
**Branch:** `dev` → `fix/orders-search-placeholder`
**Prioridade:** 🔴 ALTA
**Arquivos:** `dashboard/src/pages/orders/OrdersList.tsx`

**Tarefas:**
```bash
# 1. Criar worktree
git worktree add ../fix-orders-placeholder dev
cd ../fix-orders-placeholder
git checkout -b fix/orders-search-placeholder

# 2. Alterar placeholder na linha ~189
# De: "Buscar por pedido ou cliente..."
# Para: "Buscar por ID do pedido ou cliente..."

# 3. Validar correção
npm run test -- orders.spec.ts

# 4. Remover worktree após merge
```

**Critério de Sucesso:** 18 testes de order search passam

---

### Worktree 3: feat/audit-date-filter
**Branch:** `dev` → `feat/audit-date-filter`
**Prioridade:** 🟡 MÉDIA
**Arquivos:** 
- `dashboard/src/pages/settings/AuditLogPage.tsx`
- `dashboard/src/services/AuditService.ts`

**Tarefas Dashboard:**
```bash
git worktree add ../feat-audit-date-filter dev
cd ../feat-audit-date-filter
git checkout -b feat/audit-date-filter

# 1. Adicionar estado para date range
const [dateRange, setDateRange] = useState<{start: string, end: string}>({ start: '', end: '' });

# 2. Adicionar DatePicker component
import { DatePicker } from '../components/DatePicker';

# 3. Adicionar inputs de data no UI
<DatePicker
  label="Start Date"
  value={dateRange.start}
  onChange={(value) => setDateRange({ ...dateRange, start: value })}
/>

# 4. Passar filtros para o service
AuditService.getAll({ action, startDate, endDate });
```

**Tarefas Backend (se necessário):**
```java
// AuditService.java
public List<AuditLogDTO> getAll(String action, String startDate, String endDate) {
    // Adicionar filtro por data na query
}
```

**Critério de Sucesso:** 3 testes de audit date filter passam

---

### Worktree 4: fix/email-queue-test-selector
**Branch:** `dev` → `fix/email-queue-test-selector`
**Prioridade:** 🟡 MÉDIA
**Arquivos:** `dashboard/tests-e2e/marketing-email.spec.ts`

**Tarefas:**
```bash
git worktree add ../fix-email-queue-test dev
cd ../fix-email-queue-test
git checkout -b fix/email-queue-test-selector

# 1. Corrigir seletor na linha 149
# De: getByRole('heading', { name: /Fila de E-mails/i })
# Para: getByText('Fila de E-mails', { exact: true })

# 2. Validar
npm run test -- marketing-email.spec.ts
```

**Critério de Sucesso:** 3 testes de email queue passam

---

### Worktree 5: fix/favorites-empty-state
**Branch:** `dev` → `fix/favorites-empty-state`
**Prioridade:** 🟢 BAIXA
**Arquivos:** `dashboard/src/pages/marketing/ProductFavoritesRanking.tsx`

**Tarefas:**
```bash
git worktree add ../fix-favorites-empty dev
cd ../fix-favorites-empty
git checkout -b fix/favorites-empty-state

# 1. Revisar lógica de filtro
const filteredProducts = products?.filter(p => 
  searchTerm ? p.name.toLowerCase().includes(searchTerm.toLowerCase()) : p
) || [];

# 2. Adicionar empty state explícito
{filteredProducts.length === 0 ? (
  <div data-testid="empty-state">Nenhum produto encontrado</div>
) : (
  <Table>{/* render products */}</Table>
)}

# 3. Validar
npm run test -- favorites-ranking.spec.ts
```

**Critério de Sucesso:** 3 testes de favorite search passam

---

## Matriz de Dependência

``
SetupWizard Bug (CRÍTICO)
  └─> Impede todos os testes de setup
  └─> Bloqueia validação de fluxo completo

Orders Placeholder (ALTO)
  └─> Impede testes de order search
  └─> Bloqueia validação de filtros

Audit Date Filter (MÉDIO)
  └─> Feature não implementada
  └─> Requer mudanças no backend

Email Queue Test (MÉDIO)
  └─> Ajuste de seletor
  └─> Sem dependências

Favorites Empty State (BAIXO)
  └─> Melhoria de UX
  └─> Sem dependências críticas
```

---

## Checklist de Validação Final

Após todas as correções:

- [ ] Executar todos os testes do dashboard: `npx playwright test`
- [ ] Validar taxa de sucesso > 95%
- [ ] Executar script de validação: `./scripts/dashboard.sh`
- [ ] Documentar melhorias no MEMORIA.md
- [ ] Atualizar MAP_DASHBOARD.md se necessário
- [ ] Mesclar worktrees na branch dev (um por vez)
- [ ] Remover worktrees após merge

---

## Métricas de Sucesso

| Métrica | Atual | Meta | Pós-Correção |
|---------|-------|------|--------------|
| Testes Passando | 399/475 | 95%+ | 450/475 |
| Setup Wizard | 0% | 100% | 13/13 |
| Order Tests | 0% | 100% | 39/39 |
| Critical Bugs | 2 | 0 | 0 |
