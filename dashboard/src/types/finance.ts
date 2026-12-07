export interface FinancePage<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export type FinancePeriod = '7d' | '30d' | '90d';

export interface FinanceSnapshot {
  grossValue: number;
  result: number;
  expenses: number;
  averageMargin: number;
}

export interface FinancePeriodTotals {
  grossValueSite: number;
  grossValueManual: number;
  grossValueTotal: number;
  profitManual: number;
  profitSite: number;
  expenses: number;
  result: number;
  /** Margem realizada: lucro ÷ VGV das vendas com custo. */
  averageMargin: number;
  /** Vendas (manuais + pedidos do site) sem custo, fora do lucro. */
  salesWithoutCost: number;
  /** VGV das vendas sem custo. */
  grossWithoutCost: number;
}

export interface FinanceDailyPoint {
  date: string;
  site: number;
  manual: number;
  expenses: number;
}

export interface FinanceOriginSummary {
  id: string | null;
  name: string;
  grossValue: number;
  profit: number;
}

export interface FinanceTopProduct {
  title: string;
  quantity: number;
  grossValue: number;
}

export interface FinanceSummary {
  period: FinancePeriod;
  today: FinanceSnapshot;
  month: FinanceSnapshot;
  periodTotals: FinancePeriodTotals;
  previousPeriodTotals?: FinancePeriodTotals | null;
  dailySeries: FinanceDailyPoint[];
  origins: FinanceOriginSummary[];
  topProducts: FinanceTopProduct[];
}

/** Forma de pagamento da venda manual (PIX e cartão cobram a taxa de pagamento). */
export type SalePaymentMethod = 'CASH' | 'PIX' | 'CARD' | 'OTHER';

export interface ManualSale {
  id: string;
  saleDate: string;
  quantity: number;
  variantId: string | null;
  productTitle: string;
  productSku: string | null;
  variantLabel: string | null;
  productImageUrl: string | null;
  unitPrice: number;
  grossValue: number;
  originId: string;
  originName: string;
  /** Margem informada na regra antiga (só vendas anteriores ao lucro real). */
  marginPercent: number | null;
  /** Lucro estimado pela regra antiga (só vendas anteriores ao lucro real). */
  estimatedProfit: number | null;
  affectsStock: boolean;
  stockApplied: boolean;
  notes: string | null;
  createdAt: string;
  /** Custo unitário do produto na venda; nulo = custo não informado. */
  unitCost: number | null;
  paymentMethod: SalePaymentMethod | null;
  variableCosts: number | null;
  /** Lucro real (preço − custo − custos variáveis); nulo sem custo. */
  profit: number | null;
  /** Margem realizada (lucro ÷ receita); nula sem custo. */
  realizedMargin: number | null;
}

export interface ManualSalePayload {
  saleDate: string;
  quantity: number;
  variantId?: string | null;
  productTitle: string;
  productSku?: string | null;
  variantLabel?: string | null;
  productImageUrl?: string | null;
  unitPrice: number;
  originId: string;
  unitCost: number | null;
  paymentMethod: SalePaymentMethod;
  affectsStock: boolean;
  notes?: string | null;
}

export interface Expense {
  id: string;
  expenseDate: string;
  reason: string;
  originId: string;
  originName: string;
  amount: number;
  notes: string | null;
  createdAt: string;
}

export interface ExpensePayload {
  expenseDate: string;
  reason: string;
  originId: string;
  amount: number;
  notes?: string | null;
}

export interface SalesOrigin {
  id: string;
  name: string;
  active: boolean;
  /** Canal de venda com taxas ligado à origem (opcional). */
  channelId: string | null;
}

export interface SalesOriginPayload {
  name: string;
  active: boolean;
  channelId?: string | null;
}

/** Origem do custo de um produto: produção (ficha) ou revenda (compra). */
export type ProductCostType = 'PRODUCTION' | 'RESALE';

/**
 * Produto do catálogo com o custo vigente e o lucro de uma venda no site pelo
 * preço atual (o preço não é alterado pelo Financeiro).
 */
export interface ProductCostRow {
  variantId: string;
  productTitle: string | null;
  sku: string | null;
  variantLabel: string | null;
  imageUrl: string | null;
  price: number | null;
  costType: ProductCostType | null;
  recipeId: string | null;
  recipeName: string | null;
  purchaseCost: number | null;
  unitCost: number | null;
  validFrom: string | null;
  unitProfit: number | null;
  realizedMargin: number | null;
}

export interface ProductCostPayload {
  costType: ProductCostType;
  recipeId?: string | null;
  purchaseCost?: number | null;
}

export interface ProductCostHistoryEntry {
  costType: ProductCostType;
  recipeId: string | null;
  recipeName: string | null;
  purchaseCost: number | null;
  unitCost: number;
  validFrom: string;
}

export interface FinanceListParams {
  page?: number;
  size?: number;
  startDate?: string;
  endDate?: string;
  originId?: string;
  q?: string;
}

/**
 * Opção de produto ou variante do catálogo usada no formulário de venda.
 */
export interface FinanceProductOption {
  productId: string;
  variantId: string | null;
  title: string;
  variantLabel: string | null;
  sku: string | null;
  price: number;
  originalPrice: number | null;
  imageUrl: string | null;
  stock: number;
}

export interface Supply {
  id: string;
  name: string;
  packageQuantity: number;
  unit: string;
  packagePrice: number;
  unitCost: number;
  active: boolean;
}

export interface SupplyPayload {
  name: string;
  packageQuantity: number;
  unit: string;
  packagePrice: number;
  active: boolean;
}

export interface PricingRecipeItemInput {
  supplyId: string;
  quantity: number;
}

export interface PricingRecipeItem {
  id: string | null;
  supplyId: string;
  supplyName: string;
  supplyUnit: string;
  unitCost: number;
  quantity: number;
  totalCost: number;
}

/**
 * Taxas fixas da empresa aplicadas ao cálculo de preço de venda.
 */
export interface PricingContext {
  defaultMarginPercent: number;
  taxPercent: number;
  siteCost: number;
  paymentFeePercent: number;
  lossPercent: number;
}

/**
 * Sugestão de preço de venda para um canal de venda.
 */
export interface ChannelPriceSuggestion {
  channelId: string;
  channelName: string;
  percentFees: number;
  fixedFees: number;
  suggestedPrice: number;
  netRevenue: number;
  effectiveMarginPercent: number;
  profit: number;
}

export interface PricingRecipe {
  id: string | null;
  name: string;
  productVariantId: string | null;
  marginPercent: number;
  laborCost: number;
  fixedCost: number;
  packagingCost: number;
  notes: string | null;
  items: PricingRecipeItem[];
  suppliesCost: number;
  productionCostTotal: number;
  siteCost: number;
  variableRateTotal: number;
  suggestedPrice: number;
  profit: number;
  context: PricingContext;
  channelSuggestions: ChannelPriceSuggestion[];
  updatedAt: string | null;
  /** Produtos do catálogo cujo custo vem desta ficha (Custos dos produtos). */
  linkedProducts?: number;
}

export interface PricingRecipePayload {
  name: string;
  productVariantId?: string | null;
  marginPercent: number;
  laborCost: number;
  fixedCost: number;
  packagingCost: number;
  notes?: string | null;
  items: PricingRecipeItemInput[];
}

/**
 * Configuração das taxas fixas da empresa usadas na precificação.
 */
export interface PricingSettings {
  id: string | null;
  defaultMarginPercent: number;
  taxPercent: number;
  siteCost: number;
  paymentFeePercent: number;
  lossPercent: number;
  updatedAt: string | null;
}

export interface PricingSettingsPayload {
  defaultMarginPercent: number;
  taxPercent: number;
  siteCost: number;
  paymentFeePercent: number;
  lossPercent: number;
}

export type SalesChannelFeeType = 'PERCENT' | 'FIXED';

/**
 * Taxa cobrada por um canal de venda.
 */
export interface SalesChannelFee {
  id: string | null;
  description: string;
  feeType: SalesChannelFeeType;
  percent: number | null;
  amount: number | null;
}

export interface SalesChannelFeePayload {
  description: string;
  feeType: SalesChannelFeeType;
  percent?: number | null;
  amount?: number | null;
}

/**
 * Canal de venda com as taxas praticadas e o total de cada tipo.
 */
export interface SalesChannel {
  id: string;
  name: string;
  active: boolean;
  notes: string | null;
  fees: SalesChannelFee[];
  totalPercentFees: number;
  totalFixedFees: number;
  updatedAt: string | null;
}

export interface SalesChannelPayload {
  name: string;
  active: boolean;
  notes?: string | null;
  fees: SalesChannelFeePayload[];
}

export type StockMovementType = 'IN' | 'OUT' | 'ADJUST';

export interface StockItem {
  id: string;
  name: string;
  unit: string;
  quantity: number;
  minimumQuantity: number;
  lowStock: boolean;
  updatedAt: string;
}

export interface StockItemPayload {
  name: string;
  unit: string;
  quantity?: number;
  minimumQuantity: number;
}

export interface StockMovement {
  id: string;
  stockItemId: string;
  movementType: StockMovementType;
  quantity: number;
  reason: string;
  referenceId: string | null;
  createdAt: string;
}

export interface StockMovementPayload {
  movementType: StockMovementType;
  quantity: number;
  reason: string;
  referenceId?: string | null;
}

