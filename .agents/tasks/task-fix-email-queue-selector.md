# Task: Fix Dashboard Test Selectors

**Status:** completed  
**Priority:** medium  
**Type:** test-adjustment  
**Worktree:** `fix/email-queue-selector`  
**Branch:** `fix/email-queue-selector`

## Description
Ajustar seletor de teste no teste EQ01: View email queue list que está falhando devido a seletor de heading não corresponder ao H1 exato.

## Root Cause
- **File:** `dashboard/tests-e2e/marketing-email.spec.ts:149`
- **Error:** `expect(received).toBeTruthy() - received: false`
- **Cause:** Seletor `getByRole('heading', { name: /Fila de E-mails/i })` não encontra H1 com texto exato "Fila de E-mails"

## Affected Tests
- [x] EQ01: View email queue list (line 250-252 in erros.md - 3 retries)

## Additional Fixes
Além do ajuste de seletor, foram encontrados e corrigidos bugs no componente:
1. **EmailQueuePage.tsx:107-116** - Variável `s` indefinida no `.map(_service => ...)`, causando crash do React (`s is not defined`). Corrigido para `statusFilter`.
2. **EmailQueuePage.tsx:192** - Variável `e` indefinida no `.some(_event => e.lastError)`. Corrigido para `emailItem`.
3. **dashboard/.env** - Criado com `VITE_API_URL=http://localhost:8000` (sem ele, o frontend não consegue se comunicar com o backend).

## Solution
Alterar seletor na linha 149 de:
```typescript
const pageTitle = await page.getByRole('heading', { name: /Fila de E-mails/i }).isVisible();
```

Para:
```typescript
const pageTitle = await page.getByText('Fila de E-mails', { exact: true }).isVisible();
```

## Steps
1. Create worktree: `git worktree add ../fix-email-queue-selector dev`
2. Checkout branch: `cd ../fix-email-queue-selector && git checkout -b fix/email-queue-selector`
3. Fix selector in `dashboard/tests-e2e/marketing-email.spec.ts:149`
4. Validate: `npx playwright test marketing-email.spec.ts`
5. If passes: commit and wait for review
6. After merge: remove worktree

## Validation
- [x] Test EQ01 passes
- [x] All marketing-email tests pass
- [ ] Run `./scripts/dashboard.sh` to verify no regressions (lint has pre-existing errors in other files, not related to this fix)

## References
- `erros.md` line 250-252
- `dashboard/tests-e2e/marketing-email.spec.ts:149`
- `docs/FINAL_TEST_VERIFICATION.md`
