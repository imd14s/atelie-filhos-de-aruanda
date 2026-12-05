# 💰 Dashboard — Página Financeiro & Operação

## Objetivo Técnico

Concentrar em uma única página, com cinco abas, o controle financeiro, o estoque híbrido, as fichas de precificação, as taxas da empresa, os canais de venda e os insumos do ateliê — sem recarregar a página e mantendo o estado sincronizado com a URL (`?tab=`).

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
│   ├── RecipeDetailsModal.tsx
│   ├── SuggestedPriceCard.tsx
│   ├── SalesChannelsTab.tsx
│   ├── SalesChannelModal.tsx
│   ├── PricingSettingsPanel.tsx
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
| Precificação | `precificacao` | Fichas técnicas com custo de produção e preço base (modal com o preço por canal) |
| Insumos | `insumos` | Cadastro de insumos e custo unitário |
| Canais de Venda | `canais` | Taxas da empresa + canais de venda com a lista de taxas |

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
| `defaultMarginPercent` | `number` (opcional) | Não | Margem padrão da empresa usada em novas fichas |
| `onRetry` | `() => void` | Sim | Nova tentativa |
| `onRefresh` | `() => Promise<void>` | Sim | Recarrega após gravar |
| `onDelete` | `(recipe: PricingRecipe) => Promise<void>` | Sim | Exclusão |

### Contrato de Props — `SalesChannelsTab`

| Nome | Tipo | Obrigatório | Descrição |
|------|------|-------------|-----------|
| `channels` | `SalesChannel[]` | Sim | Canais cadastrados |
| `settings` | `PricingSettings \| null` | Sim | Taxas da empresa vigentes |
| `loading` | `boolean` | Sim | Carregamento |
| `errorMessage` | `string \| null` | Sim | Erro |
| `onRetry` | `() => void` | Sim | Nova tentativa |
| `onRefresh` | `() => Promise<void>` | Sim | Recarrega após gravar |
| `onDelete` | `(channel: SalesChannel) => Promise<void>` | Sim | Exclusão |
| `onSettingsSaved` | `(settings: PricingSettings) => void` | Sim | Confirma a gravação das taxas da empresa |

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
| `RecipeDetailsModal` | Detalhes da ficha + preço por canal | — (usa os dados da ficha) |
| `SalesChannelModal` | Criar/editar canal de venda | `createSalesChannel`, `updateSalesChannel` |
| `PricingSettingsPanel` | Taxas fixas da empresa | `updatePricingSettings` |

- `RecipeEditor` aceita percentuais como texto, converte para fração com 4 casas e exibe `SuggestedPriceCard` com a composição de custos, o lucro em reais e o preço por canal.
- A ficha edita **apenas** nome, margem, mão de obra, custos fixos, embalagem, insumos e observações; as taxas da empresa e do canal ficam nos seus próprios cadastros.
- `RecipeEditor` inicia uma ficha nova com uma linha de insumo em branco e destacada. "Adicionar insumo" insere uma nova linha em branco no topo, com a opção "SELECIONAR — escolha o insumo"; linhas sem insumo são ignoradas ao salvar.
- `SalesChannelModal` inicia um canal novo com uma linha de taxa em branco e destacada. "Adicionar taxa" insere a linha no topo; linhas completamente vazias são ignoradas ao salvar.
- `RecipeDetailsModal` abre ao clicar no card da ficha (mobile) ou no nome/botão de informações (desktop) e mostra o custo de produção, o lucro em reais preservado, o preço base e o preço de cada canal ativo.
- O lucro em reais é o mesmo no site e em todos os canais; a margem percentual resultante do canal cai quando ele cobra comissão.
- Todos os modais usam `BaseModal`, `role="alert"` para erros e `isLoading` no botão de envio.

## Estado e Reatividade

| Estado | Onde | Finalidade |
|--------|------|------------|
| `activeTab` | `FinancePage` (derivado de `useSearchParams`) | Aba atual |
| `period` | `FinancePage` | 7d, 30d ou 90d |
| `supplies` / `recipes` / `stockItems` | `FinancePage` | Dados das abas operacionais |
| `salesChannels` / `pricingSettings` | `FinancePage` | Canais de venda e taxas da empresa |
| `catalogPage` + `catalogSearch` | `FinancePage` | Paginação/busca de variantes |
| Flags `*Loading` / `*Error` | `FinancePage` | Feedback por seção |
| Estados de formulário | Modais | Criação/edição |

- Nenhum componente visual importa `axios`; toda rede passa por `FinanceService`.
- O filtro de origem da aba Financeiro é enviado ao resumo e às listas de vendas/despesas, de modo que KPIs, gráfico diário, quebra por canal, top produtos e comparativo também passam a refletir a origem escolhida.
- Ao filtrar a origem `SITE`, os pedidos pagos continuam no resumo e as vendas manuais saem do recorte; nas demais origens o site sai e as vendas/despesas da origem permanecem.
- Após gravar/excluir, o callback recarrega apenas a fonte afetada e dispara `addToast`.
- A aba Canais de Venda carrega canais e taxas da empresa; a aba Precificação carrega a taxa da empresa para sugerir a margem padrão das novas fichas.

### Implementação

```tsx
import { FinancePage } from '../../pages/finance/FinancePage';

<Route path="/financeiro" element={<FinancePage />} />
```

Trocar de aba sem recarregar:

```tsx
setSearchParams({ tab: 'precificacao' });
```

Acessar a aba de canais de venda:

```tsx
setSearchParams({ tab: 'canais' });
```

## Garantia de Qualidade

### Unitários (`FinancePage.test.tsx`)

- T01: KPIs, canais, vendas, despesas e comparativo com período anterior.
- T02: troca de aba mantendo `aria-selected` e conteúdo.
- T03: refaz a consulta ao mudar 7d/30d/90d.
- T04: filtro por origem refaz o resumo e as listas com o mesmo `originId`.
- T05: valores zerados e estados vazios sem quebrar.
- T06: erro de API com nova tentativa.

### Unitários (`RecipeEditor.test.tsx` e `RecipeDetailsModal.test.tsx`)

- Ficha nova começa com uma linha de insumo em branco, destacada e sem pré-seleção.
- "Adicionar insumo" cria a linha em branco no topo.
- Simulação envia apenas os insumos escolhidos e exibe o lucro em reais.
- Modal de detalhes mostra o preço sugerido por canal.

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
