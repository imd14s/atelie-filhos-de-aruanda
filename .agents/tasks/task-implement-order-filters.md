# Task: Implement Order Status and Date Filters

**Status:** pending  
**Priority:** high  
**Type:** missing-feature  
**Worktree:** `feat/orders-filters`  
**Branch:** `feat/orders-filters`

## Description
Implementar filtros de status e data na página de Orders que estão faltando e causam falha em 21 testes.

## Root Cause
- **File:** `dashboard/src/pages/orders/OrdersList.tsx:172-175`
- **Error:** `expect(locator).toBeVisible() failed - element(s) not found`
- **Cause:** OrdersList não implementa filtros por status e data, apenas filtro por search (ID/cliente)

## Current Implementation
```typescript
const filteredOrders = orders.filter(order =>
  order.id.toLowerCase().includes(searchTerm.toLowerCase()) ||
  order.customerName.toLowerCase().includes(searchTerm.toLowerCase())
);
```

## Missing Features
1. ❌ Status filter (PENDING, PAID, SHIPPED, DELIVERED, CANCELED)
2. ❌ Date filter
3. ❌ UI with select dropdown for filters

## Affected Tests (21 tests)
- [ ] F01: Filter by status = PENDING (line 289-291)
- [ ] F02: Filter by status = PAID (line 292-294)
- [ ] F03: Filter by status = SHIPPED (line 295-297)
- [ ] F04: Filter by status = DELIVERED (line 298-300)
- [ ] F05: Filter by status = CANCELED (line 301-303)
- [ ] F06: Filter by date = 2024-01-01 (line 304-306)
- [ ] F07: Filter by customer = João Silva (line 307-309)

## Solution

### Step 1: Add State
```typescript
const [statusFilter, setStatusFilter] = useState<string>('');
const [dateFilter, setDateFilter] = useState<string>('');
```

### Step 2: Update Filter Logic
```typescript
const filteredOrders = orders.filter(order => {
  const matchesSearch = order.id.toLowerCase().includes(searchTerm.toLowerCase()) ||
                       order.customerName.toLowerCase().includes(searchTerm.toLowerCase());
  const matchesStatus = statusFilter ? order.status === statusFilter : true;
  const matchesDate = dateFilter ? order.orderDate?.startsWith(dateFilter) : true;
  
  return matchesSearch && matchesStatus && matchesDate;
});
```

### Step 3: Add UI
```tsx
<div className="flex gap-4 mb-4">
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

  <input
    type="date"
    value={dateFilter}
    onChange={(e) => setDateFilter(e.target.value)}
    className="border rounded-lg px-4 py-2"
  />
</div>
```

## Steps
1. Create worktree: `git worktree add ../feat-orders-filters dev`
2. Checkout branch: `cd ../feat-orders-filters && git checkout -b feat/orders-filters`
3. Add state variables in `OrdersList.tsx`
4. Update filter logic
5. Add UI components
6. Validate: `npx playwright test orders.spec.ts`
7. If passes: commit and wait for review
8. After merge: remove worktree

## Validation
- [ ] All 21 order filter tests pass
- [ ] Status filter works correctly
- [ ] Date filter works correctly
- [ ] Run `./scripts/dashboard.sh` to verify no regressions

## References
- `erros.md` lines 289-309
- `dashboard/src/pages/orders/OrdersList.tsx:172-175`
- `dashboard/tests-e2e/orders.spec.ts:96-103`
- `docs/FINAL_TEST_VERIFICATION.md`
