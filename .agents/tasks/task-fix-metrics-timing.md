# Task: Fix Timing Issues in Metrics Loading

**Status:** pending  
**Priority:** low  
**Type:** timing-issue  
**Worktree:** `fix/metrics-timing`  
**Branch:** `fix/metrics-timing`

## Description
Corrigir problemas de timing no carregamento de métricas que causam falhas intermitentes em testes de Affiliate, CRM, e Configs.

## Root Cause
- **Files:** Multiple
  - `dashboard/src/pages/affiliates/AffiliatesPage.tsx`
  - `dashboard/src/pages/crm/MessagesPage.tsx`
  - `dashboard/src/pages/settings/PaymentPage.tsx`
- **Error:** Various timing-related failures
- **Cause:** Métricas carregam assincronamente e testes não aguardam properly

## Affected Tests (4 tests - intermittent)
- [ ] AFL20: Metrics display correct values (line 26 - passed on retry)
- [ ] CRM02: View review metrics (line 184 - passed on retry)
- [ ] MP04: Invalid format credentials (line 146 - passed on retry)
- [ ] FRS02: Search for non-existing product (line 193 - passed on retry)

## Solution

### Option 1: Add Loading States
```typescript
const [metricsLoading, setMetricsLoading] = useState(true);

useEffect(() => {
  loadMetrics().then(() => setMetricsLoading(false));
}, []);

// In UI
{metricsLoading ? (
  <Skeleton />
) : (
  <MetricsDisplay />
)}
```

### Option 2: Improve Test Waits
```typescript
// Wait for metrics to load
await page.waitForSelector('[data-testid="metrics-loaded"]');
```

### Option 3: Add Data Attributes
```tsx
<div data-testid="affiliates-metrics-loaded">
  {/* metrics content */}
</div>
```

## Steps
1. Create worktree: `git worktree add ../fix-metrics-timing dev`
2. Checkout branch: `cd ../fix-metrics-timing && git checkout -b fix/metrics-timing`
3. Add loading states to affected pages
4. Add data-testid attributes for metrics
5. Validate each test individually
6. Commit and wait for review
7. After merge: remove worktree

## Validation
- [ ] AFL20 test passes consistently
- [ ] CRM02 test passes consistently
- [ ] MP04 test passes consistently
- [ ] FRS02 test passes consistently
- [ ] Run `./scripts/dashboard.sh` to verify no regressions

## References
- `erros.md` lines 26, 146, 184, 193
- `dashboard/src/pages/affiliates/AffiliatesPage.tsx`
- `dashboard/src/pages/crm/MessagesPage.tsx`
- `dashboard/src/pages/settings/PaymentPage.tsx`
- `docs/FINAL_TEST_VERIFICATION.md`
