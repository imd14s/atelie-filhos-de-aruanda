# Task: Fix SetupWizard Variable Bug

**Status:** completed  
**Priority:** critical  
**Type:** implementation-error  
**Worktree:** `fix/setup-wizard-bug`  
**Branch:** `fix/setup-wizard-bug`

## Description
Corrigir bug de variável indefinida `i is not defined` no SetupWizard que está bloqueando 14 testes de setup.

## Root Cause
- **File:** `dashboard/src/pages/setup/SetupWizard.tsx:61-65`
- **Error:** `i is not defined`
- **Cause:** Código usa `_index` como parâmetro do map mas usa `i` no JSX

## Affected Tests (14 tests - 40 failures with retries)
- [ ] SW01: Complete setup with valid store name (line 363-365)
- [ ] SW02: Complete setup with full data (line 366-368)
- [ ] SW03: Setup with minimum valid name (line 369-371)
- [ ] SW04: Setup with very long name (line 372-374)
- [ ] SW05: Setup with empty store name (line 375-377)
- [ ] SW06: Setup with only spaces in name (line 378-380)
- [ ] SW07: SQL Injection attempt in name field (line 381-383)
- [ ] SW08: XSS attempt in name field (line 384-386)
- [ ] SW09: HTML tags in description field (line 387-389)
- [ ] SW10: Navigate to step 2 with valid data (line 390-392)
- [ ] SW11: Step 2 with empty city (line 393-395)
- [ ] Verify step indicator visibility (line 397-399)
- [ ] Back button functionality on step 2 (line 400-402)

## Solution
Substituir linhas 61-65 em `SetupWizard.tsx`:
```tsx
// Current (WRONG):
{[1, 2, 3].map(_index => (
  <div key={i}>{step > i ? <Check size={20} /> : i}</div>
))}

// Fixed (CORRECT):
{[1, 2, 3].map((index) => (
  <div key={index}>{step > index ? <Check size={20} /> : index}</div>
))}
```

## Completed
- [x] Fixed variable naming in `dashboard/src/pages/setup/SetupWizard.tsx:61-65`
- [x] Committed changes to branch `fix/setup-wizard-bug`
- [ ] Merge with `dev` (awaiting user approval)
- [ ] Run validation tests after merge
- [ ] Remove worktree after merge

## Steps
1. Create worktree: `git worktree add ../fix-setup-wizard-bug dev`
2. Checkout branch: `cd ../fix-setup-wizard-bug && git checkout -b fix/setup-wizard-bug`
3. Fix lines 61-65 in `dashboard/src/pages/setup/SetupWizard.tsx`
4. Validate: `npx playwright test setup.spec.ts`
5. If passes: commit and wait for review
6. After merge: remove worktree

## Validation
- [ ] All 14 setup tests pass
- [ ] No JavaScript errors in console
- [ ] Run `./scripts/dashboard.sh` to verify no regressions

## References
- `erros.md` lines 363-402
- `dashboard/src/pages/setup/SetupWizard.tsx:61-65`
- `docs/FINAL_TEST_VERIFICATION.md`
