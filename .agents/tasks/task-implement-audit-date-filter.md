# Task: Implement Audit Log Date Filter

**Status:** pending  
**Priority:** medium  
**Type:** missing-feature  
**Worktree:** `feat/audit-date-filter`  
**Branch:** `feat/audit-date-filter`

## Description
Implementar filtro por data na página de Audit Log que está faltando e causa falha em 1 teste.

## Root Cause
- **File:** `dashboard/src/pages/settings/AuditLogPage.tsx`
- **Error:** `expect(received).toBeTruthy() - received: false`
- **Cause:** AuditLogPage não implementa filtro por date range, apenas filtro por action

## Affected Tests
- [ ] AUD07: Filter by date range (start date) (line 42 in erros.md - 3 retries)

## Missing Features
1. ❌ Date range picker UI
2. ❌ Backend API support for date filtering
3. ❌ Integration between UI and API

## Solution

### Dashboard Implementation

#### Step 1: Add State
```typescript
const [dateRange, setDateRange] = useState({ start: '', end: '' });
```

#### Step 2: Add Date Picker UI
```tsx
import { DatePicker } from '../components/DatePicker';

<DatePicker
  label="Start Date"
  value={dateRange.start}
  onChange={(value) => setDateRange({ ...dateRange, start: value })}
/>
<DatePicker
  label="End Date"
  value={dateRange.end}
  onChange={(value) => setDateRange({ ...dateRange, end: value })}
/>
```

#### Step 3: Update Service Call
```typescript
AuditService.getAll({ 
  action: selectedAction, 
  startDate: dateRange.start, 
  endDate: dateRange.end 
});
```

### Backend Implementation (Requires Authorization)

#### AuditService.java
```java
public List<AuditLogDTO> getAll(String action, String startDate, String endDate) {
    // Add date filter to query
}
```

## Steps
1. Create worktree: `git worktree add ../feat-audit-date-filter dev`
2. Checkout branch: `cd ../feat-audit-date-filter && git checkout -b feat/audit-date-filter`
3. Add date picker UI in `AuditLogPage.tsx`
4. Add state for date range
5. Update AuditService call with date params
6. Validate: `npx playwright test audit.spec.ts`
7. If passes: commit and wait for review
8. After merge: remove worktree

## Validation
- [ ] Test AUD07 passes
- [ ] Date filter UI visible and functional
- [ ] Date filter integrates with backend
- [ ] Run `./scripts/dashboard.sh` to verify no regressions

## References
- `erros.md` line 42
- `dashboard/src/pages/settings/AuditLogPage.tsx`
- `dashboard/tests-e2e/audit.spec.ts:196`
- `docs/FINAL_TEST_VERIFICATION.md`
