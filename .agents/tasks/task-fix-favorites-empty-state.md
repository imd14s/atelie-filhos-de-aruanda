# Task: Fix Favorites Empty State

**Status:** pending  
**Priority:** low  
**Type:** ux-improvement  
**Worktree:** `fix/favorites-empty-state`  
**Branch:** `fix/favorites-empty-state`

## Description
Implementar empty state explícito na página de Product Favorites Ranking para quando busca por produto inexistente não retornar resultados.

## Root Cause
- **File:** `dashboard/src/pages/marketing/ProductFavoritesRanking.tsx`
- **Error:** `locator.fill: Test timeout of 60000ms exceeded`
- **Cause:** Empty state não é exibido corretamente quando busca não retorna resultados

## Affected Tests
- [ ] FRS02: Search for non-existing product (line 193 in erros.md - 3 retries)

## Solution
Adicionar empty state explícito após filtro:

```tsx
{filteredProducts.length === 0 ? (
  <div data-testid="empty-state" className="text-center py-8">
    <p className="text-gray-500">Nenhum produto encontrado</p>
  </div>
) : (
  <Table>{/* render products */}</Table>
)}
```

## Steps
1. Create worktree: `git worktree add ../fix-favorites-empty dev`
2. Checkout branch: `cd ../fix-favorites-empty && git checkout -b fix/favorites-empty-state`
3. Add empty state check in `ProductFavoritesRanking.tsx`
4. Validate: `npx playwright test favorites-ranking.spec.ts`
5. If passes: commit and wait for review
6. After merge: remove worktree

## Validation
- [ ] Test FRS02 passes
- [ ] Empty state visible when search returns no results
- [ ] Run `./scripts/dashboard.sh` to verify no regressions

## References
- `erros.md` line 193
- `dashboard/src/pages/marketing/ProductFavoritesRanking.tsx`
- `dashboard/tests-e2e/favorites-ranking.spec.ts:230`
- `docs/FINAL_TEST_VERIFICATION.md`
