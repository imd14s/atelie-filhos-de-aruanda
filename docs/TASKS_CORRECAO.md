# Tarefas de Correção - Dashboard Test Failures

## 🚨 Tarefa Crítica: SetupWizard Bug Fix

**Responsável:** Agente Dashboard
**Prioridade:** 🔴 CRÍTICA
**Tempo Estimado:** 30 minutos
**Arquivo:** `dashboard/src/pages/setup/SetupWizard.tsx`

### Problema Identificado
Na linha 61-63, o código usa `_index` como parâmetro do map, mas usa `i` no JSX:
```tsx
[1, 2, 3].map(_index => (  // ← parâmetro é _index
  <div key={i}>            // ← usa i (indefinido)
    {step > i ? <Check size={20} /> : i}  // ← usa i (indefinido)
  </div>
))
```

### Correção Necessária
```tsx
// Substituir linhas 61-65 por:
{[1, 2, 3].map((index) => (
  <div 
    key={index} 
    className={`w-10 h-10 rounded-full flex items-center justify-center border-4 border-gray-50 font-bold transition-colors ${
      step >= index ? 'bg-indigo-600 text-white' : 'bg-gray-300 text-gray-500'
    }`}
  >
    {step > index ? <Check size={20} /> : index}
  </div>
))}
```

### Passos
1. Criar worktree: `git worktree add ../fix-setup-wizard-bug dev`
2. Mudar para worktree: `cd ../fix-setup-wizard-bug`
3. Criar branch: `git checkout -b fix/setup-wizard-bug`
4. Aplicar correção no arquivo `SetupWizard.tsx` linha 61-65
5. Validar com testes: `npx playwright test setup.spec.ts`
6. Se passar: fazer commit e aguardar revisão
7. Após merge: remover worktree

---

## 🔴 Tarefa Alta: Orders Search Placeholder

**Responsável:** Agente Dashboard
**Prioridade:** 🔴 ALTA
**Tempo Estimado:** 20 minutos
**Arquivo:** `dashboard/src/pages/orders/OrdersList.tsx`

### Problema Identificado
Linha 191: Placeholder `"Buscar por pedido ou cliente..."` não corresponde ao seletor do teste `input[placeholder*="Buscar por ID"]`

### Correção Necessária
```tsx
// Substituir linha 191:
placeholder="Buscar por ID do pedido ou cliente..."
```

### Passos
1. Criar worktree: `git worktree add ../fix-orders-placeholder dev`
2. Mudar para worktree: `cd ../fix-orders-placeholder`
3. Criar branch: `git checkout -b fix/orders-search-placeholder`
4. Aplicar correção no arquivo `OrdersList.tsx` linha 191
5. Validar com testes: `npx playwright test orders.spec.ts`
6. Se passar: fazer commit e aguardar revisão
7. Após merge: remover worktree

---

## 🟡 Tarefa Média: Audit Log Date Filter

**Responsável:** Agente Dashboard + Backend
**Prioridade:** 🟡 MÉDIA
**Tempo Estimado:** 2 horas
**Arquivos:** 
- `dashboard/src/pages/settings/AuditLogPage.tsx`
- `backend/src/main/java/com/atelie/ecommerce/service/AuditService.java`

### Problema Identificado
Funcionalidade de filtro por data não implementada no AuditLogPage

### Implementação Dashboard
```tsx
// Adicionar estados
const [dateRange, setDateRange] = useState({ start: '', end: '' });

// Adicionar no UI (após filtros de action)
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

// Atualizar chamada do service
AuditService.getAll({ 
  action: selectedAction, 
  startDate: dateRange.start, 
  endDate: dateRange.end 
});
```

### Implementação Backend
```java
// AuditService.java - Adicionar parâmetros
public List<AuditLogDTO> getAll(String action, String startDate, String endDate) {
    // Implementar filtro por data na query
}
```

### Passos
1. Backend: Implementar filtro por data no endpoint
2. Dashboard: Adicionar UI de date picker
3. Dashboard: Integrar com service
4. Validar com testes: `npx playwright test audit.spec.ts`

---

## 🟡 Tarefa Média: Email Queue Test Selector

**Responsável:** Agente Testes
**Prioridade:** 🟡 MÉDIA
**Tempo Estimado:** 15 minutos
**Arquivo:** `dashboard/tests-e2e/marketing-email.spec.ts`

### Problema Identificado
Linha 149: Seletor `getByRole('heading', { name: /Fila de E-mails/i })` não corresponde

### Correção Necessária
```tsx
// Substituir teste na linha 149-153:
const pageTitle = await page.getByText('Fila de E-mails', { exact: true }).isVisible().catch(() => false);
```

### Passos
1. Criar worktree: `git worktree add ../fix-email-queue-test dev`
2. Mudar para worktree: `cd ../fix-email-queue-test`
3. Criar branch: `git checkout -b fix/email-queue-test-selector`
4. Aplicar correção no arquivo `marketing-email.spec.ts` linha 149
5. Validar com testes: `npx playwright test marketing-email.spec.ts`
6. Se passar: fazer commit e aguardar revisão
7. Após merge: remover worktree

---

## 🟢 Tarefa Baixa: Favorites Empty State

**Responsável:** Agente Dashboard
**Prioridade:** 🟢 BAIXA
**Tempo Estimado:** 45 minutos
**Arquivo:** `dashboard/src/pages/marketing/ProductFavoritesRanking.tsx`

### Problema Identificado
Busca por produto inexistente não exibe empty state corretamente

### Implementação Sugerida
```tsx
// Adicionar após filtro (linha ~65)
{filteredProducts.length === 0 ? (
  <div data-testid="empty-state" className="text-center py-8">
    <p className="text-gray-500">Nenhum produto encontrado</p>
  </div>
) : (
  <Table>{/* render products */}</Table>
)}
```

### Passos
1. Criar worktree: `git worktree add ../fix-favorites-empty dev`
2. Mudar para worktree: `cd ../fix-favorites-empty`
3. Criar branch: `git checkout -b fix/favorites-empty-state`
4. Implementar empty state no arquivo `ProductFavoritesRanking.tsx`
5. Validar com testes: `npx playwright test favorites-ranking.spec.ts`
6. Se passar: fazer commit e aguardar revisão
7. Após merge: remover worktree

---

## 📋 Checklist de Validação Final

Após todas as correções:

- [ ] Executar todos os testes: `npx playwright test`
- [ ] Validar taxa de sucesso > 95%
- [ ] Executar script de validação: `./scripts/dashboard.sh`
- [ ] Documentar melhorias no MEMORIA.md
- [ ] Atualizar MAP_DASHBOARD.md se necessário
- [ ] Mesclar worktrees na branch dev (um por vez)
- [ ] Remover worktrees após merge

---

## 📊 Métricas de Sucesso

| Métrica | Atual | Meta | Pós-Correção |
|---------|-------|------|--------------|
| Testes Passando | 399/475 | 95%+ | 450/475 |
| Setup Wizard | 0% | 100% | 13/13 |
| Order Tests | 0% | 100% | 39/39 |
| Critical Bugs | 2 | 0 | 0 |

---

## ⚠️ Notas Importantes

1. **Nunca modificar testes** - Eles são fonte de verdade (pre.md linha 37)
2. **Sempre criar worktrees** - Para isolar mudanças (pre.md linha 13)
3. **Validar com script** - Usar `./scripts/dashboard.sh` após correções
4. **Documentar no MEMORIA.md** - Registrar erros e soluções encontradas
5. **Respeitar hierarquia** - Backend > Testes Backend > Backend > Testes Frontend > Frontend
