# Task Board - Correção dos 12 Testes Restantes Dashboard

## Estado Atual (2026-05-15)

Após mergeadas as Tarefas 50–54, restam **12 testes falhando** na suite do dashboard:
- Suite total: **254/267 passando (95.1%)**, 1 skipped, 12 falhando
- Todas as falhas são pré-existentes (não introduzidas pelas tasks 50–54)
- Todas concentradas em arquivos relacionados ao fluxo de produtos

---

## TAREFA 55 - Corrigir 12 testes restantes do fluxo de produtos (Cat A + Cat B)

### Branch sugerida: `fix/dashboard-products-flow-validation`
### Worktree: `../fix-dashboard-products-flow-validation`

### Prioridade: MÉDIA (única falha restante na suite dashboard)

### ⚠️ AUTORIZAÇÃO NECESSÁRIA
Esta tarefa modifica TANTO o COMPONENTE quanto TESTES. Justificativas:
- **Componente (Cat B)**: Bug de validação numérica que contradiz a mensagem de erro exibida ao usuário.
- **Testes (Cat A)**: Selectors apontam para títulos que não existem no DOM real; mocks de variant sem campo obrigatório `media`.

---

### PARTE A — Correções no COMPONENTE (Cat B, fix de bug de validação)

#### A.1 `dashboard/src/pages/products/ProductForm.tsx` (linha ~300)

**Bug:** A validação rejeita `price === originalPrice` mas o toast diz "menor ou **igual**":
```tsx
// CÓDIGO ATUAL (errado — rejeita igual)
if (finalOriginalPrice && finalPrice >= finalOriginalPrice) {
  addToast("O Preço promocional deve ser menor ou igual ao Preço Original.", "error");
  return;
}

// CORREÇÃO (deve aceitar igual, conforme a mensagem)
if (finalOriginalPrice && finalPrice > finalOriginalPrice) {
  addToast("O Preço promocional deve ser menor ou igual ao Preço Original.", "error");
  return;
}
```

**Validação contra backend:** Backend (`Product.java:128`, `ProductService.java:274-309`) NÃO valida relação preço/original. Aceita qualquer valor. A regra é puramente UX do frontend, e a UX descrita pelo toast é "≤". Logo a regra correta é `>`.

**Impacto esperado:** desbloqueia 9 cenários DDT + 1 Flow + 1 Simulation (11 dos 12 testes).

---

### PARTE B — Correções nos TESTES (Cat A, fix de selectors/mocks)

#### B.1 `dashboard/src/pages/products/ProductIntegrationDDT.test.tsx` (linha 465)

**Bug:** O seletor `getAllByTitle('Editar')` (match exato) procura em `VariantsManager.tsx:93` que tem `title="Editar variante"`. Não encontra.

```tsx
// ANTES
const editButtons = screen.getAllByTitle('Editar');

// DEPOIS
const editButtons = screen.getAllByTitle('Editar variante');
```

#### B.2 `dashboard/src/pages/products/ProductForm.test.tsx` (linha ~593)

**Bug:** Mock de variant sem `media`. Componente requer mídia para "Atualizar Variante" → validação rejeita → segunda variante nunca é adicionada → botão "Remover variante" nunca aparece (só renderiza com `variants.length > 1`).

Adicionar `media` ao mockProductWithVariant:
```tsx
const mockProductWithVariant = {
    id: 'p1',
    category: '1',
    variants: [
        {
            id: 'v1',
            title: 'Variante 1',
            description: 'Desc 1',
            sku: 'SKU-1',
            price: 10,
            stock: 5,
            color: 'Red',
            weight: 100, height: 10, width: 10, length: 10,
            imageUrl: 'https://example.com/img.png',
            media: [{
                id: 'm1',
                url: 'https://example.com/img.png',
                type: 'IMAGE',
                isMain: true
            }]
        }
    ]
};
```

---

### Regras
- Padrão camelCase, nomes ≥4 chars (exceções: `sku`, `url`, `cep`, `api`, `cpf`, `cnpj`, `gtin`).
- Comentar cada função com seu propósito, parâmetros e retorno.
- Criar worktree `../fix-dashboard-products-flow-validation` + branch a partir de `dev`.
- Validar com: `npx jest src/pages/products/ src/pages/orders/ --verbose`
- Após passarem: `npx jest --testPathIgnorePatterns='/tests-e2e/'` (deve passar 100% — 266/267, 1 skipped).
- Solicitar autorização antes de mergear em `dev`.

### Testes que devem passar após correção (12)
- ProductIntegrationDDT (9): Troca de Pai (PATCH), SKU Duplicado Local, Limpeza de Preço Original, Limpeza de Descrição, Limpeza de Cor e Tamanho, Update em Massa, Sanitização XSS, Variante Principal Inválida, Alteração Manual de Estoque
- ProductIntegrationFlow (1): Create -> Edit -> Swap Parent
- ProductFlowSimulation (1): Create -> Edit -> Empty Check -> Add New
- ProductForm (1): should handle variant editing and removal

### Hierarquia respeitada
- Backend (fonte de verdade) confirmou que a regra `>=` no frontend é incorreta → Cat B legítimo.
- Mocks alinhados com interfaces reais (`Product`, `ProductVariant` em `types/product.ts`).
- Selectors alinhados com markup real (`VariantsManager.tsx`).
