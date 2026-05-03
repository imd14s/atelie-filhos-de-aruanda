# Dashboard Test Failures - Task Index

**Data de Criação:** 2026-05-03  
**Total de Tasks:** 7  
**Status:** pending  
**Source:** `erros.md` analysis

---

## Summary

| Category | Tasks | Tests Affected | Priority |
|----------|-------|----------------|----------|
| **Test Adjustment** | 1 | 1 | medium |
| **Implementation Error** | 2 | 20 | critical/high |
| **Missing Feature** | 2 | 22 | high/medium |
| **UX Improvement** | 1 | 1 | low |
| **Timing Issue** | 1 | 4 | low |
| **TOTAL** | **7** | **48** | - |

---

## Tasks List

### 1. Test Adjustment (1 task)

#### task-fix-email-queue-selector.md
- **Description:** Fix email queue test selector
- **Priority:** medium
- **Tests:** EQ01 (1 test, 3 retries)
- **Effort:** 15 min
- **Status:** pending

### 2. Implementation Errors (2 tasks)

#### task-fix-setup-wizard-bug.md 🔴
- **Description:** Fix undefined variable `i` in SetupWizard
- **Priority:** critical
- **Tests:** SW01-SW11 (14 tests, 40 failures)
- **Effort:** 30 min
- **Status:** pending

#### task-fix-orders-placeholder.md
- **Description:** Fix orders search placeholder text
- **Priority:** high
- **Tests:** S01-S06 (6 tests, 18 failures)
- **Effort:** 20 min
- **Status:** pending

### 3. Missing Features (2 tasks)

#### task-implement-order-filters.md
- **Description:** Implement order status and date filters
- **Priority:** high
- **Tests:** F01-F07 (21 tests)
- **Effort:** 2 hours
- **Status:** pending

#### task-implement-audit-date-filter.md
- **Description:** Implement audit log date filter
- **Priority:** medium
- **Tests:** AUD07 (1 test, 3 retries)
- **Effort:** 2 hours
- **Status:** pending

### 4. UX Improvements (1 task)

#### task-fix-favorites-empty-state.md
- **Description:** Add empty state for favorites search
- **Priority:** low
- **Tests:** FRS02 (1 test, 3 retries)
- **Effort:** 45 min
- **Status:** pending

### 5. Timing Issues (1 task)

#### task-fix-metrics-timing.md
- **Description:** Fix timing issues in metrics loading
- **Priority:** low
- **Tests:** AFL20, CRM02, MP04, FRS02 (4 tests)
- **Effort:** 1 hour
- **Status:** pending

---

## Execution Order

### Phase 1: Critical Fixes (30 min)
1. `task-fix-setup-wizard-bug.md` - Blocks 14 tests

### Phase 2: High Priority (20 min)
2. `task-fix-orders-placeholder.md` - Blocks 6 tests

### Phase 3: Missing Features (4 hours)
3. `task-implement-order-filters.md` - Implements 21 tests worth of features
4. `task-implement-audit-date-filter.md` - Implements 1 test worth of features

### Phase 4: Test Adjustments (15 min)
5. `task-fix-email-queue-selector.md` - Fix 1 test selector

### Phase 5: UX & Timing (1h 45min)
6. `task-fix-favorites-empty-state.md` - Improve UX
7. `task-fix-metrics-timing.md` - Fix timing issues

---

## Validation

After completing all tasks:
- [ ] Execute all tests: `npx playwright test`
- [ ] Validate success rate > 95%
- [ ] Run `./scripts/dashboard.sh`
- [ ] Update `docs/MEMORIA.md`
- [ ] Remove worktrees after merge

---

## Expected Results

| Metric | Before | After |
|--------|--------|-------|
| Tests Passing | 399 (84.0%) | 471+ (99.2%+) |
| Tests Failing | 76 (16.0%) | <4 (<0.8%) |
| Critical Bugs | 2 | 0 |
| Missing Features | 2 | 0 |

---

## References

- Source: `erros.md`
- Analysis: `docs/FINAL_TEST_VERIFICATION.md`
- Workflow: `.agents/workflows/pre.md`
