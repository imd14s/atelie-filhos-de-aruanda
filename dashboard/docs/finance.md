# 💰 Dashboard — Página Financeiro & Operação

## Objetivo Técnico

Concentrar em uma única página, com quatro abas, o controle financeiro, o estoque híbrido, as fichas de precificação e os insumos do ateliê — sem recarregar a página e mantendo o estado sincronizado com a URL (`?tab=`).

## Localização

```
dashboard/src/
├── pages/finance/
│   ├── FinancePage.tsx
│   └── FinancePage.test.tsx
├── components/finance/
│   ├── FinanceOverviewTab.tsx
│   ├── FinanceSummarySection.tsx
│   ├── SaleModal.tsx
│   ├── ExpenseModal.tsx
│   ├── StockTab.tsx
│   ├── StockItemModal.tsx
│   ├── StockMovementModal.tsx
│   ├── PricingTab.tsx
│   ├── RecipeEditor.tsx
│   ├── SuggestedPriceCard.tsx
│   ├── SuppliesTab.tsx
│   └── SupplyModal.tsx
├── services/FinanceService.ts
└── types/finance.ts
```

## Tecnologias e Bibliotecas

- React + Vite + TypeScript estrito (sem `any`/`@ts-ignore`).
- Tailwind CSS (mobile-first), `lucide-react` para ícones, `recharts` para gráficos.
- `BaseModal`, `Button`, `MobileCard`, `Skeleton` da pasta `components/ui`.
- `ToastContext` para feedback global.

## Especificação de UI

### Abas (`FinancePage`)

| Aba | Chave | Conteúdo |
|-----|-------|----------|
| Financeiro | `financeiro` | Cards de KPI, gráfico diário, canais, vendas e despesas |
| Estoque | `estoque` | Saldo das variantes do site + itens avulsos com movimentações |
| Precificação | `precificacao` | Fichas técnicas com preço sugerido |
| Insumos | `insumos` | Cadastro de insumos e custo unitário |

- `role="tab"` + `aria-selected`, alvo mínimo de 44px, rolagem horizontal apenas na barra de abas.
- Os dados de cada aba são carregados sob demanda (`useEffect` por aba ativa).

### Contrato de Props — `StockTab`

| Nome | Tipo | Obrigatório | Descrição |
|------|------|-------------|-----------|
| `stockItems` | `StockItem[]` | Sim | Itens avulsos |
| `stockLoading` | `boolean` | Sim | Estado de carregamento |
| `stockError` | `string \| null` | Sim | Mensagem de erro |
| `onRetryStock` | `() => void` | Sim | Nova tentativa |
| `onRefreshStock` | `() => Promise<void>` | Sim | Recarrega após gravar |
| `onDeleteStockItem` | `(item: StockItem) => Promise<void>` | Sim | Exclusão |
| `catalogPage` | `FinancePage<FinanceProductOption> \| null` | Sim | Página de variantes do site |
| `catalogLoading` | `boolean` | Sim | Carregamento das variantes |
| `catalogError` | `string \| null` | Sim | Erro das variantes |
| `catalogSearch` | `string` | Sim | Busca por título/SKU |
| `onChangeCatalogSearch` | `(value: string) => void` | Sim | Atualiza busca |
| `onChangeCatalogPage` | `(page: number) => void` | Sim | Paginação |
| `onRefreshCatalog` | `() => Promise<void>` | Sim | Recarrega variantes |

### Contrato de Props — `PricingTab`

| Nome | Tipo | Obrigatório | Descrição |
|------|------|-------------|-----------|
| `recipes` | `PricingRecipe[]` | Sim | Fichas cadastradas |
| `supplies` | `Supply[]` | Sim | Insumos disponíveis |
| `loading` | `boolean` | Sim | Carregamento |
| `errorMessage` | `string \| null` | Sim | Erro |
| `onRetry` | `() => void` | Sim | Nova tentativa |
| `onRefresh` | `() => Promise<void>` | Sim | Recarrega após gravar |
| `onDelete` | `(recipe: PricingRecipe) => Promise<void>` | Sim | Exclusão |

### Contrato de Props — `SuppliesTab`

| Nome | Tipo | Obrigatório | Descrição |
|------|------|-------------|-----------|
| `supplies` | `Supply[]` | Sim | Insumos |
| `loading` | `boolean` | Sim | Carregamento |
| `errorMessage` | `string \| null` | Sim | Erro |
| `onRetry` | `() => void` | Sim | Nova tentativa |
| `onRefresh` | `() => Promise<void>` | Sim | Recarrega após gravar |
| `onDelete` | `(supply: Supply) => Promise<void>` | Sim | Exclusão |

### Modais

| Componente | Modo | Serviço chamado |
|------------|------|-----------------|
| `SaleModal` | Criar/editar venda manual | `createSale`, `updateSale`, `searchCatalogOptions` |
| `ExpenseModal` | Criar/editar despesa | `createExpense`, `updateExpense` |
| `SupplyModal` | Criar/editar insumo | `createSupply`, `updateSupply` |
| `StockItemModal` | Criar/editar item avulso | `createStockItem`, `updateStockItem` |
| `StockMovementModal` | Movimentar variante ou item avulso | `adjustCatalogVariantStock`, `addStockMovement` |
| `RecipeEditor` | Criar/editar ficha + simulação | `simulateRecipe`, `createRecipe`, `updateRecipe` |

- `RecipeEditor` aceita percentuais como texto, converte para fração com 4 casas e exibe `SuggestedPriceCard` com a composição de custos.
- Todos os modais usam `BaseModal`, `role="alert"` para erros e `isLoading` no botão de envio.

## Estado e Reatividade

| Estado | Onde | Finalidade |
|--------|------|------------|
| `activeTab` | `FinancePage` (derivado de `useSearchParams`) | Aba atual |
| `period` | `FinancePage` | 7d, 30d ou 90d |
| `supplies` / `recipes` / `stockItems` | `FinancePage` | Dados das abas operacionais |
| `catalogPage` + `catalogSearch` | `FinancePage` | Paginação/busca de variantes |
| Flags `*Loading` / `*Error` | `FinancePage` | Feedback por seção |
| Estados de formulário | Modais | Criação/edição |

- Nenhum componente visual importa `axios`; toda rede passa por `FinanceService`.
- Após gravar/excluir, o callback recarrega apenas a fonte afetada e dispara `addToast`.

### Implementação

```tsx
import { FinancePage } from '../../pages/finance/FinancePage';

<Route path="/financeiro" element={<FinancePage />} />
```

Trocar de aba sem recarregar:

```tsx
setSearchParams({ tab: 'precificacao' });
```

## Garantia de Qualidade

### Unitários (`FinancePage.test.tsx`)

- T01: KPIs, canais, vendas, despesas e comparativo com período anterior.
- T02: troca de aba mantendo `aria-selected` e conteúdo.
- T03: refaz a consulta ao mudar 7d/30d/90d.
- T04: valores zerados e estados vazios sem quebrar.
- T05: erro de API com nova tentativa.

### Comandos

```bash
cd dashboard
npm run typecheck
npm run lint
npx jest src/pages/finance src/components/finance --testPathIgnorePatterns="/tests-e2e/"
```

## Credenciais e Variáveis de Ambiente

| Chave | Descrição | Obrigatória |
|-------|-----------|-------------|
| `VITE_API_URL` | URL base da API do backend | Sim |

> O token do administrador é anexado pelo interceptor de `src/api/axios.ts`; nenhum componente armazena JWT diretamente.
