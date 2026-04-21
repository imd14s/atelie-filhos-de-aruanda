---

## Auditoria de Código - Desalinhamento com pre.md

### REGRA 1: Código em inglês (887+ violações)
### REGRA 2: camelCase (inconsistência em arquivos)
### REGRA 3: Variáveis de uma letra (1103+ violações)
### REGRA 4: Comentários JSDoc (95%+ sem documentação)

---

## Plano de Correção por Projeto

### 1. BACKEND (`backend/`)

#### Prioridade: BAIXA
**Justificativa:** Maioria do código já segue padrões. Violações mainly em comments e logs de debug.

| Tipo | Qtd Estimada | Ação |
|------|-------------|------|
| Strings PT em logs | ~50 | Substituir por EN |
| Comentários JSDoc | ~30 functions | Adicionar docs |
| Variáveis de 1 letra | ~20 | Refatorar |

**Arquivos críticos:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/**/*.java`
- `backend/src/main/java/com/atelie/ecommerce/api/**/*.java`

**Comando lint:** `./gradlew checkstyleMain` (se configurado)

---

### 2. FRONTEND LOJA (`frontend/`)

#### Prioridade: CRÍTICA
**Justificativa:** Maior volume de violações. ~500+ strings PT em serviços e páginas.

| Tipo | Qtd Estimada | Ação |
|------|-------------|------|
| Strings PT em services | ~300 | Migrar para EN |
| Strings PT em pages | ~250 | Migrar para EN |
| Variáveis de 1 letra | ~400 | Refatorar |
| Comentários JSDoc | ~100 functions | Adicionar docs |

**Arquivos críticos:**
- `frontend/src/services/*.ts` - TODOS sem JSDoc
- `frontend/src/pages/*.tsx` - TODOS sem JSDoc
- `frontend/src/utils/*.ts` - TODOS sem JSDoc
- `frontend/src/components/*.tsx` - Parcialmente documentado

**ETAPAS:**
```
FASE 1: Services
├── authService.ts    → JSDoc + strings EN
├── productService.ts → JSDoc + strings EN
├── orderService.ts   → JSDoc + strings EN
├── cartService.ts    → JSDoc + strings EN
└── [... demais services]

FASE 2: Pages
├── OrdersPage.tsx
├── CartPage.tsx
├── ProductPage.tsx
├── CheckoutPage.tsx
└── [... demais pages]

FASE 3: Utils & Components
├── imageUtils.ts
├── formatters.ts
└── [... utils]

FASE 4: Refatoração de variáveis
├── Map callbacks: p → productItem
├── Filter callbacks: o → orderItem
├── Array indices: i → indexPosition
└── Event handlers: e → eventObject
```

**Comando lint:** `npm run lint` (verificar package.json)

---

### 3. DASHBOARD ADMIN (`dashboard-admin/`)

#### Prioridade: CRÍTICA
**Justificativa:** ~350+ strings PT, ~400+ variáveis de 1 letra.

| Tipo | Qtd Estimada | Ação |
|------|-------------|------|
| Strings PT em services | ~200 | Migrar para EN |
| Strings PT em pages | ~150 | Migrar para EN |
| Variáveis de 1 letra | ~500 | Refatorar |
| Comentários JSDoc | ~80 functions | Adicionar docs |

**Arquivos críticos:**
- `dashboard-admin/src/services/*.ts`
- `dashboard-admin/src/pages/**/*.tsx`
- `dashboard-admin/src/components/**/*.tsx`
- `dashboard-admin/src/utils/*.ts`

**ETAPAS:**
```
FASE 1: Services
├── OrderService.ts    → JSDoc + strings EN
├── ProductService.ts → JSDoc + strings EN
├── UserService.ts   → JSDoc + strings EN
└── [... demais services]

FASE 2: Pages
├── orders/OrdersList.tsx
├── orders/OrderDetailModal.tsx
├── settings/*.tsx
└── [... demais pages]

FASE 3: Utils
├── validation.ts
├── imageUtils.ts
└── patchUtils.ts
```

**Comando lint:** `npm run lint` (verificar package.json)

---

## Ordem de Execução Recomendada

1. **frontend/** (maior impacto, mais violações)
2. **dashboard-admin/** (segundo maior)
3. **backend/** (menor volume)

---

## Checklist de Verificação

### Para cada arquivo:
- [ ] Strings PT → EN
- [ ] Variáveis de 1 letra refatoradas
- [ ] JSDoc em funções exportadas
- [ ] camelCase verificado
- [ ] Run lint/typecheck após 修改

---

## Notas

- **Testes NÃO devem ser modificados** (fonte de verdade por pre.md)
- **Backend NÃO modificar sem autorização** (requer aprovação)
- Priorizar serviços (services/) primeiro, depois páginas