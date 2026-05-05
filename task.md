# Task: Dashboard Order Module - Error Handling & Test Coverage

## 🎯 Objetivo
Corrigir bugs críticos no módulo de pedidos do Dashboard e implementar cobertura de testes DDT completa para garantir resiliência e segurança no tratamento de erros da API.

---

## 📋 Contexto da Auditoria

### Erros Identificados
1. **BaseModal.tsx:22** - `ReferenceError: e is not defined`
   - Parâmetro nomeado `_event` mas corpo usa `e.key`
   - Causa erro em produção ao pressionar ESC

2. **API Error 409** - Order Status Update
   - Backend retorna 409 Conflict ao cancelar pedido já cancelado
   - Frontend não trata erro especificamente
   - UX pobre: usuário não entende falha

3. **Falta de Testes**
   - `BaseModal.test.tsx` - INEXISTENTE
   - `OrderDetailModal.test.tsx` - INEXISTENTE  
   - `OrdersList.test.tsx` - Incompleto (falta testes de erro 409/500)

---

## 🏗️ Hierarquia de Implementação

Respeitar estritamente: **Backend (API) > Testes Backend > Frontend Tests > Frontend**

1. **Backend** (Já implementado - Fonte da Verdade)
   - `OrderService.cancel()` retorna 409 se pedido já cancelado
   - Valida status do pedido antes de cancelar

2. **Testes do Dashboard** (Espelho do Backend)
   - Criar testes que espelham comportamento do backend
   - Testar 409, 500, XSS, boundary cases

3. **Dashboard** (Implementação)
   - Corrigir bugs identificados
   - Tratar erros adequadamente
   - Manter layout/design inalterados

---

## 📝 Tarefas por Agente

### Agent 1: Criação de BaseModal.test.tsx

**Arquivo:** `dashboard/src/components/ui/BaseModal.test.tsx`

**Cenários Obrigatórios (DDT):**
```typescript
const BASE_MODAL_SCENARIOS = [
  { id: 'CF01', description: 'Renderiza modal quando isOpen=true', isOpen: true, expectedVisible: true },
  { id: 'CF02', description: 'Fecha com tecla ESC', isOpen: true, action: 'ESC', expectOnClose: true },
  { id: 'CF03', description: 'Fecha com clique no overlay', isOpen: true, action: 'OVERLAY_CLICK', expectOnClose: true },
  { id: 'CF04', description: 'Fecha com botão X', isOpen: true, action: 'CLOSE_BUTTON', expectOnClose: true },
  { id: 'BC01', description: 'Não renderiza quando isOpen=false', isOpen: false, expectedVisible: false },
  { id: 'BC02', description: 'Não fecha com ESC quando isOpen=false', isOpen: false, action: 'ESC', expectOnClose: false },
  { id: 'SEC01', description: 'Sanitiza children contra XSS', isOpen: true, childContent: '<script>alert("xss")</script>', expectedVisible: true }
] as const;
```

**Requisitos:**
- [ ] Seguir padrão DDT com matriz de dados
- [ ] Usar `@testing-library/react`
- [ ] Testar renderização condicional
- [ ] Testar eventos (ESC, overlay, botão)
- [ ] Validar que children são renderizados
- [ ] Testar que listener é removido no unmount

---

### Agent 2: Criação de OrderDetailModal.test.tsx

**Arquivo:** `dashboard/src/pages/orders/__tests__/OrderDetailModal.test.tsx`

**Cenários Obrigatórios (DDT):**
```typescript
const CANCEL_SCENARIOS = [
  // Happy Path
  { id: 'CF01', description: 'Cancela pedido com motivo válido', orderStatus: 'PAID', reason: 'Fora de estoque', apiError: null, expectedToast: 'success', expectedClose: true },
  
  // Domain Errors
  { id: 'FE01', description: 'Rejeita cancelamento sem motivo', orderStatus: 'PAID', reason: '', apiError: null, expectedAlert: true, expectedClose: false },
  { id: 'FE02', description: 'Trata erro 409 (pedido já cancelado)', orderStatus: 'PAID', reason: 'Desistência', apiError: { response: { status: 409 } }, expectedToast: 'error', expectedClose: false },
  { id: 'FE03', description: 'Trata erro 500 (erro genérico)', orderStatus: 'PAID', reason: 'Erro sistema', apiError: { response: { status: 500 } }, expectedToast: 'error', expectedClose: false },
  
  // Boundary Cases
  { id: 'BC01', description: 'Cancela com motivo longo (500 chars)', orderStatus: 'PAID', reason: 'a'.repeat(500), apiError: null, expectedToast: 'success', expectedClose: true },
  { id: 'BC02', description: 'Cancela com motivo mínimo (1 char)', orderStatus: 'PAID', reason: 'a', apiError: null, expectedToast: 'success', expectedClose: true },
  
  // Security
  { id: 'SEC01', description: 'XSS via cancelReason', orderStatus: 'PAID', reason: '<script>alert("xss")</script>', apiError: { response: { status: 400 } }, expectedToast: 'error', expectedClose: false }
] as const;
```

**Requisitos:**
- [ ] Mock `OrderService.cancel`, `OrderService.createReverseLogistics`, `OrderService.refund`
- [ ] Mock `useToast` context
- [ ] Testar modal de cancelamento
- [ ] Testar modal de reembolso (confirmRefund)
- [ ] Testar logística reversa
- [ ] Testar tratamento de erro 409
- [ ] Testar tratamento de erro 500
- [ ] Testar XSS sanitization
- [ ] Testar que modal fecha apenas em caso de sucesso

---

### Agent 3: Atualização de OrdersList.test.tsx

**Arquivo:** `dashboard/src/pages/orders/OrdersList.test.tsx`

**Novos Cenários a Adicionar:**
```typescript
// Adicionar após linha 61
it('should handle 409 error when canceling already canceled order', async () => {
  const axiosError = { response: { status: 409, data: { message: 'Pedido já cancelado' } };
  (OrderService.cancel as jest.Mock).mockRejectedValue(axiosError);
  // ... teste
});

it('should handle 500 error when API fails', async () => {
  const axiosError = { response: { status: 500, data: { message: 'Erro interno' } };
  (OrderService.cancel as jest.Mock).mockRejectedValue(axiosError);
  // ... teste
});
```

**Requisitos:**
- [ ] Manter testes existentes
- [ ] Adicionar teste de erro 409
- [ ] Adicionar teste de erro 500
- [ ] Adicionar testes de filtro por status
- [ ] Adicionar testes de busca por cliente
- [ ] Manter padrão DDT

---

### Agent 4: Correção BaseModal.tsx

**Arquivo:** `dashboard/src/components/ui/BaseModal.tsx`

**Correção Obrigatória (Linha 21-22):**
```typescript
// ❌ ANTES (QUEBRADO)
const handleEsc = (_event: KeyboardEvent) => {
  if (e.key === 'Escape') onClose(); // Erro: 'e' is not defined
};

// ✅ DEPOIS (CORRIGIDO)
const handleEsc = (event: KeyboardEvent) => {
  if (event.key === 'Escape') onClose();
};
```

**Restrições:**
- [ ] NÃO modificar layout/design
- [ ] NÃO modificar estrutura do JSX
- [ ] Apenas corrigir referência da parâmetro
- [ ] Manter tipagem TypeScript

---

### Agent 5: Correção OrderDetailModal.tsx

**Arquivo:** `dashboard/src/pages/orders/OrderDetailModal.tsx`

**Correções Obrigatórias:**

1. **Tratamento de Erro 409 (Linha 92-94):**
```typescript
// ❌ ANTES (GENÉRICO)
} catch (error) {
  console.error('Erro ao cancelar pedido:', error);
  alert('Ocorreu um erro ao cancelar o pedido.');
}

// ✅ DEPOIS (ESPECÍFICO)
} catch (error) {
  const axiosError = error as { response?: { status?: number; data?: { message?: string } };
  
  if (axiosError?.response?.status === 409) {
    addToast('Este pedido já foi cancelado.', 'error');
  } else {
    console.error('Erro ao cancelar pedido:', error);
    addToast('Ocorreu um erro ao cancelar o pedido.', 'error');
  }
}
```

2. **Sanitização de XSS (Linha 205-210):**
```typescript
// Adicionar sanitização antes de enviar
const sanitizedReason = cancelReason.replace(/<[^>]*>/g, '').trim();
await OrderService.cancel(order.id, sanitizedReason);
```

**Restrições:**
- [ ] NÃO modificar layout/design
- [ ] NÃO modificar estrutura do JSX
- [ ] Manter todos ícones e cores
- [ ] Apenas tratamento de erro e sanitização

---

## 🧪 Validação

### Critérios de Aceite
- [ ] `BaseModal.test.tsx` - 7/7 testes passando
- [ ] `OrderDetailModal.test.tsx` - 11/11 testes passando
- [ ] `OrdersList.test.tsx` - 6/6 testes passando
- [ ] `BaseModal.tsx` - Compila sem erros TypeScript
- [ ] `OrderDetailModal.tsx` - Compila sem erros TypeScript
- [ ] Nenhum layout/design foi modificado
- [ ] ToastContext usado para feedback
- [ ] Modal permanece aberto em erro 409

### Comandos de Validação
```bash
# Rodar testes do módulo
cd dashboard
npm test -- BaseModal.test.tsx
npm test -- OrderDetailModal.test.tsx
npm test -- OrdersList.test.tsx

# Validar build
npm run build
```

---

## 📚 Referências

- **DDT Standard:** `.agents/skills/ddt.md`
- **UI/UX Guidelines:** `.agents/skills/ui-ux.md`
- **Memory:** `docs/MEMORIA.md`
- **Hierarquia:** `pre.md` linha 33

---

## ⚠️ Regras Importantes

1. **NUNCA modificar testes sem autorização** - São fonte da verdade
2. **NUNCA modificar backend sem autorização** - Fonte primária
3. **NUNCA modificar layout/design** - Apenas lógica
4. **Sempre usar worktree** - Criar branch isolada
5. **Validar individualmente** - Testes unitários primeiro

---

## 📊 Cronograma

| Agente | Tarefa | Duração |
|--------|--------|---------|
| Agent 1 | BaseModal.test.tsx | 30 min |
| Agent 2 | OrderDetailModal.test.tsx | 1 hora |
| Agent 3 | OrdersList.test.tsx update | 30 min |
| Agent 4 | BaseModal.tsx fix | 5 min |
| Agent 5 | OrderDetailModal.tsx fix | 15 min |

**Total Estimado:** ~2h 50min

---

**Status:** ✅ Concluído
**Prioridade:** ALTA
**Risk Level:** BAIXO (correções pontuais)

## ✅ Resumo da Implementação

### Arquivos Criados/Modificados
- [x] `dashboard/src/components/ui/BaseModal.test.tsx` - 7 testes DDT + 1 teste de unmount
- [x] `dashboard/src/pages/orders/__tests__/OrderDetailModal.test.tsx` - 11+ testes DDT
- [x] `dashboard/src/pages/orders/OrdersList.test.tsx` - Adicionado tratamento de erro 409/500
- [x] `dashboard/src/components/ui/BaseModal.tsx` - Corrigido parâmetro `event` (linha 21-22)
- [x] `dashboard/src/pages/orders/OrderDetailModal.tsx` - Tratamento de erro 409 e sanitização XSS

### Bugs Corrigidos
1. **BaseModal.tsx:22** - `ReferenceError: e is not defined` ✅
2. **API Error 409** - Tratamento específico para pedido já cancelado ✅
3. **XSS Vulnerability** - Sanitização do motivo de cancelamento ✅

### Branches Mergeadas
- [x] fix/basemodal-esc-reference
- [x] fix/orderdetailmodal-409-handling
- [x] feat/basemodal-test-ddt
- [x] feat/orderdetailmodal-test-ddt
- [x] agent3/orders-list-test
