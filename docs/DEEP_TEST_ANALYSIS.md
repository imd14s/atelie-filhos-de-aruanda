# 🔍 Análise Profunda - Todos os Testes Falhando do Dashboard

**Data:** 2026-05-03  
**Fonte:** `erros.md`  
**Total de Testes:** 475  
**Total Falhas Únicas:** 32 testes (sem contar retries)  
**Total Falhas (com retries):** 86 falhas  
**Taxa de Sucesso:** 84.0% (399/475)

---

## 📊 Categorização Completa das Falhas

### Categoria 1: SetupWizard - Bug de Variável (14 testes)
**Status:** 🔴 BLOQUEADOR  
**Arquivo:** `dashboard/src/pages/setup/SetupWizard.tsx:61-65`  
**Erro:** `i is not defined`  
**Causa:** Variável `i` usada ao invés de `index`

| # | Teste | Arquivo | Linha |
|---|-------|---------|-------|
| 363 | SW01: Complete setup with valid store name | setup.spec.ts | 122 |
| 366 | SW02: Complete setup with full data | setup.spec.ts | 122 |
| 369 | SW03: Setup with minimum valid name (3 chars) | setup.spec.ts | 122 |
| 372 | SW04: Setup with very long name | setup.spec.ts | 122 |
| 375 | SW05: Setup with empty store name | setup.spec.ts | 122 |
| 378 | SW06: Setup with only spaces in name | setup.spec.ts | 122 |
| 381 | SW07: SQL Injection attempt in name field | setup.spec.ts | 122 |
| 384 | SW08: XSS attempt in name field | setup.spec.ts | 122 |
| 387 | SW09: HTML tags in description field | setup.spec.ts | 122 |
| 390 | SW10: Navigate to step 2 with valid data | setup.spec.ts | 142 |
| 393 | SW11: Step 2 with empty city | setup.spec.ts | 142 |
| 397 | SetupWizard: Verify step indicator visibility | setup.spec.ts | 216 |
| 400 | SetupWizard: Back button functionality on step 2 | setup.spec.ts | 223 |
| 402 | (Adicional) | setup.spec.ts | - |

**Padrão de Erro:** `locator.fill: Test timeout` ou `expect().toBeGreaterThanOrEqual()`  
**Solução:** Corrigir linha 63 de `SetupWizard.tsx`: `i` → `index`

---

### Categoria 2: Order Search - Placeholder Incorreto (6 testes)
**Status:** 🔴 BLOQUEADOR  
**Arquivo:** `dashboard/src/pages/orders/OrdersList.tsx:191`  
**Erro:** Placeholder não corresponde  
**Causa:** Placeholder: `"Buscar por pedido ou cliente..."` vs Teste: `"Buscar por ID"`

| # | Teste | Arquivo | Linha | Erro Específico |
|---|-------|---------|-------|-----------------|
| 261 | S01: Search by valid order ID | orders.spec.ts | 139 | timeout 60s |
| 264 | S02: Search by non-existent order ID | orders.spec.ts | 139 | timeout 60s |
| 268 | S04: SQL Injection attempt in search | orders.spec.ts | 139 | timeout 60s |
| 271 | S05: Search by customer name | orders.spec.ts | 139 | timeout 60s |
| 274 | S06: XSS attempt in search field | orders.spec.ts | 139 | timeout 60s |
| 286 | Verify search input exists | orders.spec.ts | 185 | element not found |

**Padrão de Erro:** `locator.fill: Test timeout of 60000ms exceeded`  
**Solução:** Alterar placeholder para `"Buscar por ID do pedido ou cliente..."`

---

### Categoria 3: Order Filters - Elemento Não Encontrado (21 testes)
**Status:** 🔴 BLOQUEADOR  
**Arquivo:** `dashboard/src/pages/orders/OrdersList.tsx`  
**Erro:** `expect(locator).toBeVisible() failed - element(s) not found`  
**Causa:** Filtros não estão presentes na UI ou não renderizam

| # | Teste | Arquivo | Linha |
|---|-------|---------|-------|
| 289 | F01: Filter by status = PENDING | orders.spec.ts | 194 |
| 290 | F01 retry #1 | orders.spec.ts | 194 |
| 291 | F01 retry #2 | orders.spec.ts | 194 |
| 292 | F02: Filter by status = PAID | orders.spec.ts | 194 |
| 293 | F02 retry #1 | orders.spec.ts | 194 |
| 294 | F02 retry #2 | orders.spec.ts | 194 |
| 295 | F03: Filter by status = SHIPPED | orders.spec.ts | 194 |
| 296 | F03 retry #1 | orders.spec.ts | 194 |
| 297 | F03 retry #2 | orders.spec.ts | 194 |
| 298 | F04: Filter by status = DELIVERED | orders.spec.ts | 194 |
| 299 | F04 retry #1 | orders.spec.ts | 194 |
| 300 | F04 retry #2 | orders.spec.ts | 194 |
| 301 | F05: Filter by status = CANCELED | orders.spec.ts | 194 |
| 302 | F05 retry #1 | orders.spec.ts | 194 |
| 303 | F05 retry #2 | orders.spec.ts | 194 |
| 304 | F06: Filter by date = 2024-01-01 | orders.spec.ts | 194 |
| 305 | F06 retry #1 | orders.spec.ts | 194 |
| 306 | F06 retry #2 | orders.spec.ts | 194 |
| 307 | F07: Filter by customer = João Silva | orders.spec.ts | 194 |
| 308 | F07 retry #1 | orders.spec.ts | 194 |
| 309 | F07 retry #2 | orders.spec.ts | 194 |

**Padrão de Erro:** `expect(locator).toBeVisible() failed - element(s) not found`  
**Solução:** Verificar se filtros estão implementados na OrdersList.tsx

---

### Categoria 4: Email Queue - Seletor Incorreto (1 teste)
**Status:** 🟡 MÉDIA  
**Arquivo:** `dashboard/tests-e2e/marketing-email.spec.ts:153`  
**Erro:** `expect(received).toBeTruthy() - received: false`

| # | Teste | Arquivo | Linha |
|---|-------|---------|-------|
| 250 | EQ01: View email queue list | marketing-email.spec.ts | 153 |
| 251 | EQ01 retry #1 | marketing-email.spec.ts | 153 |
| 252 | EQ01 retry #2 | marketing-email.spec.ts | 153 |

**Código do Teste:**
```typescript
const hasEmptyState = await page.getByText(/Nenhum e-mail|encontrado na fila/i).isVisible();
expect(pageTitle || hasTable || hasEmptyState).toBeTruthy();
```

**Solução:** Ajustar seletor para `getByText('Fila de E-mails', { exact: true })`

---

### Categoria 5: Audit Log Date Filter - Feature Faltando (1 teste)
**Status:** 🟡 MÉDIA  
**Arquivo:** `dashboard/src/pages/settings/AuditLogPage.tsx`  
**Erro:** `expect(received).toBeTruthy() - received: false`

| # | Teste | Arquivo | Linha |
|---|-------|---------|-------|
| 42 | AUD07: Filter by date range (start date) | audit.spec.ts | 237 |

**Solução:** Implementar filtro por data no AuditLogPage

---

### Categoria 6: Outros Testes Falhando (6 testes)

#### 6.1 Affiliate Metrics
| # | Teste | Arquivo | Linha | Erro |
|---|-------|---------|-------|------|
| 26 | AFL26: Metrics display correct values (not NaN) | affiliates.spec.ts | 151 | `expect().toBeTruthy()` |

#### 6.2 Mercado Pago Config
| # | Teste | Arquivo | Linha | Erro |
|---|-------|---------|-------|------|
| 146 | MP04: Invalid format credentials | configs.spec.ts | 102 | `expect().toContainText()` |

#### 6.3 CRM Review Metrics
| # | Teste | Arquivo | Linha | Erro |
|---|-------|---------|-------|------|
| 184 | CRM02: View review metrics | crm.spec.ts | 407 | `expect().toBeTruthy()` |

#### 6.4 Favorites Ranking Search
| # | Teste | Arquivo | Linha | Erro |
|---|-------|---------|-------|------|
| 193 | FRS02: Search for non-existing product | favorites-ranking.spec.ts | 230 | timeout 60s |

---

## 📈 Resumo por Arquivo de Teste

| Arquivo | Testes Falhando | % do Total |
|---------|-----------------|------------|
| setup.spec.ts | 14 | 2.9% |
| orders.spec.ts | 27 (6 + 21 filtros) | 5.7% |
| marketing-email.spec.ts | 3 | 0.6% |
| audit.spec.ts | 1 | 0.2% |
| affiliates.spec.ts | 1 | 0.2% |
| configs.spec.ts | 1 | 0.2% |
| crm.spec.ts | 1 | 0.2% |
| favorites-ranking.spec.ts | 1 | 0.2% |
| **TOTAL** | **32 únicos** | **6.7%** |

**Com retries:** 86 falhas no total

---

## 🎯 Priorização de Correções

### Prioridade CRÍTICA ( 🔴 )
Estes bugs bloqueiam múltiplos testes e devem ser corrigidos primeiro:

1. **SetupWizard Bug** - 14 testes bloqueados
   - Arquivo: `dashboard/src/pages/setup/SetupWizard.tsx:63`
   - Correção: `i` → `index`
   - Impacto: 2.9% dos testes

2. **Orders Search Placeholder** - 6 testes bloqueados
   - Arquivo: `dashboard/src/pages/orders/OrdersList.tsx:191`
   - Correção: Adicionar "ID" no placeholder
   - Impacto: 1.3% dos testes

3. **Orders Filters UI** - 21 testes bloqueados
   - Arquivo: `dashboard/src/pages/orders/OrdersList.tsx`
   - Investigação: Verificar implementação dos filtros
   - Impacto: 4.4% dos testes

### Prioridade ALTA ( 🟠 )
4. **Audit Date Filter** - 1 teste
   - Feature não implementada
   - Requer backend + frontend

### Prioridade MÉDIA ( 🟡 )
5. **Email Queue Selector** - 1 teste (3 com retry)
   - Ajuste de seletor de teste

6. **Outros 4 testes** - Variados
   - Possivelmente timing ou dados de seed

---

## 🔍 Investigação Adicional Necessária

### Testes que Passaram no Retry
Estes testes falharam inicialmente mas passaram nos retries. Devem ser investigados:

- AFL26: Metrics (retry #1 passed) - Timing de API
- AUD42: Audit date (retry #1 passed) - Timing de API  
- MP146: MercadoPago (retry #1 passed) - Timing de config
- CRM184: Review metrics (retry #1 passed) - Timing de dados
- FRS193: Favorites search (retry #1 passed) - Timing de renderização

### Testes Removidos/Não Implementados
Conforme `erros.md`, estes estão marcados com `-` (não executados):

- AFL14, AFL15: Security tests
- ACVAL01-05: Validation tests
- FSC01-FSC19: Fiscal integration (18 testes)
- FRSEC01-03: Security tests
- SNC01, SNC04: Staff notifications
- Email campaign tests

**Total não implementados:** ~28 testes

---

## 📋 Plano de Ação Atualizado

### Descoberta Crítica: Filtros Não Implementados

**Investigação da OrdersList.tsx (linhas 172-175):**
```typescript
const filteredOrders = orders.filter(order =>
  order.id.toLowerCase().includes(searchTerm.toLowerCase()) ||
  order.customerName.toLowerCase().includes(searchTerm.toLowerCase())
);
```

**Problema:** A OrdersList.tsx **NÃO** implementa:
- Filtros por status (PENDING, PAID, SHIPPED, DELIVERED, CANCELED)
- Filtro por data
- A UI não tem selects ou datepickers para filtros

**Conclusão:** Os 21 testes de filtro estão corretos - a implementação que está incompleta!

### Fase 1: Correções Críticas (2-3 horas)
1. [ ] Corrigir SetupWizard.tsx linha 63 (i → index)
2. [ ] Corrigir OrdersList.tsx placeholder linha 191
3. [ ] **NOVO:** Implementar filtros de status na OrdersList.tsx
4. [ ] **NOVO:** Implementar filtro por data na OrdersList.tsx
5. [ ] Validar: 14 + 6 + 21 = 41 testes devem passar

### Fase 2: Features Faltantes (3 horas)
6. [ ] Implementar AuditLog date filter UI
7. [ ] Implementar AuditLog date filter backend
8. [ ] Validar: 1 teste deve passar

### Fase 3: Ajustes de Teste (30 min)
9. [ ] Corrigir EmailQueue selector
10. [ ] Validar: 3 testes devem passar

### Fase 4: Investigação Timing (1 hora)
11. [ ] Revisar loading states
12. [ ] Adicionar waits apropriados
13. [ ] Validar: 4 testes devem passar

**Total Esperado:** 32 + 41 (retries) = 73 testes recuperados  
**Nova Taxa de Sucesso:** (399 + 73) / 475 = 99.2%

---

## 🧪 Hipóteses Adicionais

### Hipótese 1: Orders Filters Não Implementados
Os 21 testes de filtro de orders podem estar falhando porque:
- Os filtros não existem na UI
- Os filtros existem mas usam seletores diferentes
- Os filtros dependem de dados que não carregam

**Ação:** Ler `OrdersList.tsx` para verificar implementação

### Hipótese 2: Efeito Cascata do SetupWizard
Como o SetupWizard falha cedo, pode causar falhas em cascata:
- Sessão não é criada corretamente
- Dados não persistem
- Próximos testes são afetados

**Ação:** Corrigir SetupWizard primeiro e re-executar

### Hipótese 3: Problems de Seed Data
Alguns testes podem falhar por falta de dados:
- Affiliate metrics
- CRM review metrics
- Favorites ranking

**Ação:** Verificar scripts de seed do backend

---

## 📊 Métricas Atualizadas

| Métrica | Valor |
|---------|-------|
| Total Testes | 475 |
| Sucesso | 399 (84.0%) |
| Falhas Únicas | 32 (6.7%) |
| Falhas com Retries | 86 (18.1%) |
| Retries Bem Sucedidos | ~5 (1.0%) |
| Não Implementados | ~28 (5.9%) |
| **Crítico (consertável)** | **41 testes** |
| **Alta Prioridade** | **3 testes** |
| **Média Prioridade** | **8 testes** |
| **Baixa Prioridade** | **4 testes** |

---

**Próxima Ação Imediata:** Ler `OrdersList.tsx` para verificar se filtros estão implementados
