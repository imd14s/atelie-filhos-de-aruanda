# Task: Fix Orders Search Placeholder

**Status:** pending  
**Priority:** high  
**Type:** implementation-error  
**Worktree:** `fix-orders-placeholder`  
**Branch:** `fix/orders-placeholder`

## Description
Corrigir placeholder do input de busca de pedidos que não corresponde ao seletor esperado pelos testes.

## Root Cause
- **File:** `dashboard/src/pages/orders/OrdersList.tsx:191`
- **Error:** `locator.fill: Test timeout of 60000ms exceeded`
- **Cause:** Placeholder atual: `"Buscar por pedido ou cliente..."` vs Teste espera: `"Buscar por ID"`

## Affected Tests (6 tests - 18 failures with retries)
- [ ] S01: Search by valid order ID (line 261-263)
- [ ] S02: Search by non-existent order ID (line 264-266)
- [ ] S04: SQL Injection attempt in search (line 268-270)
- [ ] S05: Search by customer name (line 271-273)
- [ ] S06: XSS attempt in search field (line 274-276)
- [ ] Verify search input exists (line 286-288)

## Solution
Alterar linha 191 em `OrdersList.tsx`:
```tsx
// Current (WRONG):
placeholder="Buscar por pedido ou cliente..."

// Fixed (CORRECT):
placeholder="Buscar por ID do pedido ou cliente..."
```

## Steps
1. Create worktree: `git worktree add ../fix-orders-placeholder dev`
2. Checkout branch: `cd ../fix-orders-placeholder && git checkout -b fix/orders-placeholder`
3. Fix line 191 in `dashboard/src/pages/orders/OrdersList.tsx`
4. Validate: `npx playwright test orders.spec.ts`
5. If passes: commit and wait for review
6. After merge: remove worktree

## Validation
- [ ] All 6 order search tests pass
- [ ] Search input visible and functional
- [ ] Run `./scripts/dashboard.sh` to verify no regressions

## References
- `erros.md` lines 261-288
- `dashboard/src/pages/orders/OrdersList.tsx:191`
- `dashboard/tests-e2e/orders.spec.ts:137`
- `docs/FINAL_TEST_VERIFICATION.md`
