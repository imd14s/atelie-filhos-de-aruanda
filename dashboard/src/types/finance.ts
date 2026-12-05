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
  averageMargin: number;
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
  siteMarginConfigured: boolean;
  siteMarginPercent: number | null;
}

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
  marginPercent: number;
  estimatedProfit: number;
  affectsStock: boolean;
  stockApplied: boolean;
  notes: string | null;
  createdAt: string;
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
  marginPercent: number;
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
}

export interface SalesOriginPayload {
  name: string;
  active: boolean;
}

export interface FinanceSettings {
  siteMarginPercent: number | null;
  siteMarginConfigured: boolean;
}

export interface FinanceSettingsPayload {
  siteMarginPercent: number | null;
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

