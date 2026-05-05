# Auditoria: Módulo de Pedidos - Dashboard

## 📋 Resumo Executivo

**Data:** 2026-05-05  
**Escopo:** `BaseModal.tsx`, `OrderDetailModal.tsx`, `OrdersList.test.tsx`  
**Status:** Crítico - Bugs em produção

---

## 🔴 Erros Identificados

### 1. BaseModal.tsx:22 - ReferenceError

**Erro:** `Uncaught ReferenceError: e is not defined at handleEsc (BaseModal.tsx:22:13)`

**Causa Raiz:**
```typescript
// Linha 21-22
const handleEsc = (_event: KeyboardEvent) => {
  if (e.key === 'Escape') onClose(); // ❌ Parâmetro é '_event' mas usa 'e'
};
```

**Solução:**
```typescript
const handleEsc = (event: KeyboardEvent) => {
  if (event.key === 'Escape') onClose();
};
```

**Impacto:** Modal não fecha com ESC, vaza memória (listener não removido)

---

### 2. API Error 409 - Order Status Update

**Erro:** `:8000/api/orders/70000000-0000-0000-0000-000000000001/status:1 Failed to load resource: the server responded with a status of 409 ()`

**Causa Raiz:**
- Backend retorna `409 Conflict` quando pedido já está cancelado
- Frontend trata todos erros igualmente (genérico)
- UX pobre: usuário não entende motivo da falha

**Local:** `OrderDetailModal.tsx:92-94` e `OrdersList.tsx:129-130`

**Solução:**
```typescript
} catch (error) {
  const axiosError = error as { response?: { status?: number } };
  
  if (axiosError?.response?.status === 409) {
    addToast('Este pedido já foi cancelado.', 'error');
  } else {
    addToast('Ocorreu um erro ao cancelar o pedido.', 'error');
  }
}
```

---

### 3. Falta de Testes

| Arquivo | Status | Cobertura |
|---------|--------|-----------|
| `BaseModal.test.tsx` | ❌ Inexistente | 0% |
| `OrderDetailModal.test.tsx` | ❌ Inexistente | 0% |
| `OrdersList.test.tsx` | ⚠️ Incompleto | 40% |

**O que falta:**
- Testes de erro 409/500
- Testes de XSS injection
- Testes de boundary (motivo vazio, motivo longo)
- Testes de estado (modal aberto/fechado)

---

## 🧪 Análise de Testes Atuais

### OrdersList.test.tsx (Linha 40-61)

**Problemas Identificados:**
```typescript
it('should open cancel modal and cancel order', async () => {
  (OrderService.cancel as jest.Mock).mockResolvedValue({} as never);
  render(<OrdersPage />);
  
  const cancelButtons = await screen.findAllByTitle('Cancelar Pedido');
  fireEvent.click(cancelButtons[1]);
  
  expect(screen.getByText('Cancelar Pedido')).toBeInTheDocument();
  
  const textArea = screen.getByPlaceholderText(/Ex: Produto fora de estoque/i);
  fireEvent.change(textArea, { target: { value: 'Motivo de teste' } });
  
  const confirmButton = screen.getByText('Confirmar Cancelamento');
  fireEvent.click(confirmButton);
  
  await waitFor(() => {
    expect(OrderService.cancel).toHaveBeenCalledWith('ORD2', 'Motivo de teste');
    // ❌ FALTA: Testar erro 409
    // ❌ FALTA: Testar erro 500
    // ❌ FALTA: Testar toast de erro
    // ❌ FALTA: Testar que modal permanece em caso de erro
  });
});
```

---

## 📊 Matriz de Risco

| Componente | Bug | Impacto | Urgência |
|------------|-----|---------|----------|
| `BaseModal.tsx` | `e is not defined` | Funcionalidade quebrada | ALTA |
| `OrderDetailModal.tsx` | Erro 409 não tratado | UX pobre | MÉDIA |
| `BaseModal.test.tsx` | Inexistente | Regressão silenciosa | ALTA |
| `OrderDetailModal.test.tsx` | Inexistente | Regressão silenciosa | ALTA |

---

## 🔧 Correções Necessárias

### Prioridade 1: BaseModal.tsx (5 min)
- [ ] Corrigir `e is not defined` (linha 22)

### Prioridade 2: OrderDetailModal.tsx (15 min)
- [ ] Tratar erro 409 especificamente
- [ ] Sanitizar XSS no cancelReason
- [ ] Usar ToastContext ao invés de alert()

### Prioridade 3: Criação de Testes (2h)
- [ ] Criar `BaseModal.test.tsx` (7 cenários)
- [ ] Criar `OrderDetailModal.test.tsx` (11 cenários)
- [ ] Atualizar `OrdersList.test.tsx` (adicionar 409/500)

---

## 📈 Métricas de Sucesso

- [ ] 0 ReferenceErrors
- [ ] 100% tratamento de erro 409
- [ ] 100% tratamento de erro 500
- [ ] 0 XSS vulnerabilities
- [ ] 100% cobertura de testes nos 3 arquivos
- [ ] 0 modificações de layout/design

---

## 📚 Lições Aprendidas

1. **Parâmetro nomeado incorretamente** causa erro em cascata
2. **Tratamento genérico de erro** esconde informação útil do usuário
3. **Falta de testes** permite bugs em produção
4. **ToastContext** já existe mas não estava sendo usado

---

## 🔗 Referências

- Backend API: `backend/src/main/java/.../OrderService.java`
- Frontend: `dashboard/src/pages/orders/OrderDetailModal.tsx`
- DDT Standard: `.agents/skills/ddt.md`
- Memory: `docs/MEMORIA.md`

---

**Próxima Ação:** Implementar correções conforme task.md
