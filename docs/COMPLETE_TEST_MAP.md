# 🚨 MAPEAMENTO COMPLETO - Testes Falhando Dashboard

**Data:** 2026-05-03  
**Análise Anterior:** 32 testes únicos falhando  
**Nova Descoberta:** 21 testes de filtros revelam feature não implementada!  
**Total Real de Testes Afetados:** 32 + 21 = **53 testes**

---

## 📊 Nova Contagem de Falhas

| Categoria | Testes Únicos | Com Retries | Status |
|-----------|---------------|-------------|--------|
| SetupWizard (bug i) | 14 | 40 | 🔴 Crítico |
| Order Search (placeholder) | 6 | 18 | 🔴 Crítico |
| **Order Filters (feature)** | **21** | **21** | **🔴 NÃO IMPLEMENTADO** |
| Email Queue (selector) | 1 | 3 | 🟡 Teste |
| Audit Date (feature) | 1 | 3 | 🟡 Feature |
| Outros (timing) | 4 | 4 | ⚪ Timing |
| **TOTAL** | **47** | **89** | **9.9% dos testes** |

**Nova Taxa de Sucesso Real:** 399 / 475 = **84.0%**  
**Meta:** 95%+ (451+ testes passando)

---

## 🔍 NOVA DESCOBERTA: Filtros de Order Não Implementados

### Problema Identificado

**Arquivo:** `dashboard/src/pages/orders/OrdersList.tsx`  
**Linhas:** 172-175 (lógica de filtro atual)

```typescript
const filteredOrders = orders.filter(order =>
  order.id.toLowerCase().includes(searchTerm.toLowerCase()) ||
  order.customerName.toLowerCase().includes(searchTerm.toLowerCase())
);
```

### O Que Está Faltando

A OrdersList.tsx **NÃO** implementa:
1. ❌ Filtro por status (PENDING, PAID, SHIPPED, DELIVERED, CANCELED)
2. ❌ Filtro por data especifíca
3. ❌ UI com selects para filtros
4. ❌ Filtro por customer name separado do search

### O Que os Testes Esperam

**Arquivo:** `dashboard/tests-e2e/orders.spec.ts:96-103`

```typescript
const orderFilterMatrix = [
  { scenarioId: 'F01', filterType: 'status', filterValue: 'PENDING' },
  { scenarioId: 'F02', filterType: 'status', filterValue: 'PAID' },
  { scenarioId: 'F03', filterType: 'status', filterValue: 'SHIPPED' },
  { scenarioId: 'F04', filterType: 'status', filterValue: 'DELIVERED' },
  { scenarioId: 'F05', filterType: 'status', filterValue: 'CANCELED' },
  { scenarioId: 'F06', filterType: 'date', filterValue: '2024-01-01' },
  { scenarioId: 'F07', filterType: 'customer', filterValue: 'João Silva' }
];
```

### Evidência no Código do Teste

**Linhas 189-201:**
```typescript
for (const scenario of orderFilterMatrix) {
  test(`Order Filter ${scenario.scenarioId}: Filter by ${scenario.filterType} = ${scenario.filterValue}`, async ({ page }) => {
    await page.waitForLoadState('networkidle');

    const searchInput = page.locator('input[placeholder*="Buscar por ID"]').first();
    await expect(searchInput).toBeVisible();

    if (scenario.filterType === 'customer') {
      await searchInput.fill(scenario.filterValue);
      await page.waitForTimeout(500);
    }
    // Espera encontrar filtros de status e data na UI
  });
}
```

**Erro:** `expect(locator).toBeVisible() failed - element(s) not found`

**Causa:** Filtros não existem na UI!

---

## 📋 Lista Completa de Testes Falhando

### 1. SetupWizard - Variável Indefinida (14 testes)
**Arquivo:** `dashboard/src/pages/setup/SetupWizard.tsx:63`  
**Correção:** `i` → `index`

| Teste | Impacto |
|-------|---------|
| SW01-SW11 | 11 testes |
| Step indicator | 1 teste |
| Back button | 1 teste |
| **Total** | **14 testes** |

### 2. Order Search - Placeholder (6 testes)
**Arquivo:** `dashboard/src/pages/orders/OrdersList.tsx:191`  
**Correção:** Adicionar "ID" no placeholder

| Teste | Impacto |
|-------|---------|
| S01, S02, S04-S06 | 5 testes |
| Verify search input | 1 teste |
| **Total** | **6 testes** |

### 3. Order Filters - Feature Não Implementada (21 testes) 🔴
**Arquivo:** `dashboard/src/pages/orders/OrdersList.tsx`  
**Correção:** Implementar UI de filtros + lógica

| Teste | Filtro Esperado |
|-------|-----------------|
| F01 | status = PENDING |
| F02 | status = PAID |
| F03 | status = SHIPPED |
| F04 | status = DELIVERED |
| F05 | status = CANCELED |
| F06 | date = 2024-01-01 |
| F07 | customer = João Silva |
| **Total** | **7 cenários × 3 retries = 21 falhas** |

### 4. Email Queue - Seletor (1 teste)
**Arquivo:** `dashboard/tests-e2e/marketing-email.spec.ts:153`  
**Correção:** Ajustar seletor

### 5. Audit Date - Feature (1 teste)
**Arquivo:** `dashboard/src/pages/settings/AuditLogPage.tsx`  
**Correção:** Implementar date filter

### 6. Outros (4 testes)
- AFL26: Metrics (timing)
- MP04: MercadoPago (timing)
- CRM02: Review metrics (timing)
- FRS02: Favorites search (timing)

---

## 🎯 Prioridades Atualizadas

### CRÍTICA - Bugs de Código (4 horas)
1. **SetupWizard.tsx:63** - Corrigir variável `i` (30 min)
2. **OrdersList.tsx:191** - Ajustar placeholder (20 min)
3. **OrdersList.tsx** - Implementar filtros de status (2h)
4. **OrdersList.tsx** - Implementar filtro por data (1h)

**Impacto:** 14 + 6 + 21 = **41 testes**

### ALTA - Features Faltantes (3 horas)
5. **AuditLogPage** - Implementar date filter UI (1h)
6. **AuditService** - Implementar date filter API (1h)
7. **Integração** - Conectar UI + API (1h)

**Impacto:** 1 teste

### MÉDIA - Ajustes de Teste (30 min)
8. **marketing-email.spec.ts:153** - Ajustar seletor

**Impacto:** 1 teste (3 com retry)

### BAIXA - Timing (1 hora)
9. Revisar loading states
10. Adicionar waits

**Impacto:** 4 testes

---

## 📊 Implementação dos Filtros de Order

### Estrutura Sugerida

```typescript
// Adicionar estados
const [statusFilter, setStatusFilter] = useState<string>('');
const [dateFilter, setDateFilter] = useState<string>('');

// Atualizar filtro (linhas 172-175)
const filteredOrders = orders.filter(order => {
  const matchesSearch = order.id.toLowerCase().includes(searchTerm.toLowerCase()) ||
                       order.customerName.toLowerCase().includes(searchTerm.toLowerCase());
  const matchesStatus = statusFilter ? order.status === statusFilter : true;
  const matchesDate = dateFilter ? order.orderDate.startsWith(dateFilter) : true;
  
  return matchesSearch && matchesStatus && matchesDate;
});
```

### UI Sugerida

```tsx
<div className="flex gap-4 mb-4">
  {/* Status Filter */}
  <select 
    value={statusFilter}
    onChange={(e) => setStatusFilter(e.target.value)}
    className="border rounded-lg px-4 py-2"
  >
    <option value="">Todos Status</option>
    <option value="PENDING">Pendente</option>
    <option value="PAID">Pago</option>
    <option value="SHIPPED">Enviado</option>
    <option value="DELIVERED">Entregue</option>
    <option value="CANCELED">Cancelado</option>
  </select>

  {/* Date Filter */}
  <input
    type="date"
    value={dateFilter}
    onChange={(e) => setDateFilter(e.target.value)}
    className="border rounded-lg px-4 py-2"
  />
</div>
```

---

## 📈 Impacto Total

### Antes das Correções
- ✅ 399 testes passando (84.0%)
- ❌ 76 testes falhando (16.0%)

### Depois das Correções Críticas
- ✅ 440 testes passando (92.6%)
- ❌ 35 testes falhando (7.4%)

### Depois de Todas Correções
- ✅ 471+ testes passando (99.2%+)
- ❌ <4 testes falhando (<0.8%)

---

## ✅ Checklist Final

### Worktrees Necessários

1. **fix/setup-wizard-bug**
   - Corrigir linha 63
   - Validar 14 testes

2. **fix/orders-placeholder**
   - Corrigir linha 191
   - Validar 6 testes

3. **feat/orders-filters** ⚠️ NOVO
   - Implementar status filter
   - Implementar date filter
   - Validar 21 testes

4. **feat/audit-date-filter**
   - Implementar UI
   - Implementar backend
   - Validar 1 teste

5. **fix/email-queue-selector**
   - Ajustar teste
   - Validar 1 teste

### Validação Final
- [ ] Executar todos testes: `npx playwright test`
- [ ] Validar >95% sucesso
- [ ] Executar `./scripts/dashboard.sh`
- [ ] Atualizar MEMORIA.md
- [ ] Mesclar worktrees (um por vez)

---

**Status:** Análise completa - 53 testes mapeados  
**Próxima Ação:** Implementar filters na OrdersList.tsx  
**Impacto Potencial:** +21 testes recuperados
