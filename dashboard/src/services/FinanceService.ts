import { api } from '../api/axios';
import type {
  Expense,
  ExpensePayload,
  FinanceListParams,
  FinancePage,
  FinancePeriod,
  FinanceProductOption,
  FinanceSummary,
  ManualSale,
  ManualSalePayload,
  PricingRecipe,
  PricingRecipePayload,
  PricingSettings,
  PricingSettingsPayload,
  ProductCostHistoryEntry,
  ProductCostPayload,
  ProductCostRow,
  SalesChannel,
  SalesChannelPayload,
  SalesOrigin,
  SalesOriginPayload,
  StockItem,
  StockItemPayload,
  StockMovement,
  StockMovementPayload,
  Supply,
  SupplyPayload
} from '../types/finance';

interface CatalogVariantApiItem {
  id?: string;
  variantId?: string;
  productId?: string;
  sku?: string | null;
  title?: string;
  price?: number | null;
  originalPrice?: number | null;
  stock?: number | null;
  color?: string | null;
  size?: string | null;
  imageUrl?: string | null;
  images?: string[] | null;
  media?: Array<{ url?: string; type?: string }> | null;
}

interface CatalogVariantApiPage {
  content?: CatalogVariantApiItem[];
  totalElements?: number;
  totalPages?: number;
  number?: number;
  size?: number;
  first?: boolean;
  last?: boolean;
}

/**
 * Monta o rótulo legível da variante a partir de cor e tamanho.
 *
 * @param color cor cadastrada na variante
 * @param size tamanho cadastrado na variante
 * @returns rótulo combinado ou nulo quando ambos estiverem vazios
 */
function buildVariantLabel(color?: string | null, size?: string | null): string | null {
  const parts = [color?.trim(), size?.trim()].filter((part): part is string => Boolean(part));
  return parts.length > 0 ? parts.join(' • ') : null;
}

/**
 * Seleciona a melhor URL de imagem disponível para uma variante do catálogo.
 *
 * @param item registro devolvido pelo endpoint de variantes
 * @returns URL da imagem principal ou nula quando ausente
 */
function resolveVariantImageUrl(item: CatalogVariantApiItem): string | null {
  if (item.imageUrl && item.imageUrl.trim().length > 0) {
    return item.imageUrl;
  }
  const firstImage = (item.images ?? []).find((candidate) => Boolean(candidate && candidate.trim().length > 0));
  if (firstImage) {
    return firstImage;
  }
  const mediaImage = (item.media ?? []).find(
    (mediaItem) => mediaItem.type !== 'VIDEO' && Boolean(mediaItem.url && mediaItem.url.trim().length > 0)
  );
  return mediaImage?.url ?? null;
}

/**
 * Converte um item de variante da API para a opção usada nas telas financeiras.
 *
 * @param item registro devolvido pelo endpoint de variantes
 * @returns opção normalizada de produto do catálogo
 */
function mapCatalogVariant(item: CatalogVariantApiItem): FinanceProductOption {
  return {
    productId: item.productId ?? '',
    variantId: item.id ?? item.variantId ?? null,
    title: item.title ?? 'Produto sem título',
    variantLabel: buildVariantLabel(item.color, item.size),
    sku: item.sku ?? null,
    price: Number(item.price ?? 0),
    originalPrice: item.originalPrice !== undefined && item.originalPrice !== null
      ? Number(item.originalPrice)
      : null,
    imageUrl: resolveVariantImageUrl(item),
    stock: Number(item.stock ?? 0)
  };
}

/**
 * Serviço HTTP do módulo financeiro do painel administrativo.
 */
export const FinanceService = {
  /**
   * Obtém o resumo financeiro consolidado (hoje, mês, período atual e anterior).
   *
   * @param period janela de análise ('7d', '30d' ou '90d')
   * @param originId origem exata para recortar todos os indicadores, ou nula
   * @returns resumo financeiro completo retornado pela API
   */
  getSummary: async (period: FinancePeriod = '30d', originId?: string): Promise<FinanceSummary> => {
    const { data } = await api.get<FinanceSummary>('/admin/finance/summary', {
      params: { period, originId }
    });
    return data;
  },

  /**
   * Lista as vendas manuais paginadas com filtros opcionais.
   *
   * @param params filtros de página, período, origem e busca textual
   * @returns página de vendas manuais registradas
   */
  listSales: async (params?: FinanceListParams): Promise<FinancePage<ManualSale>> => {
    const { data } = await api.get<FinancePage<ManualSale>>('/admin/finance/sales', { params });
    return data;
  },

  /**
   * Registra uma nova venda manual.
   *
   * @param payload dados da venda a gravar no servidor
   * @returns venda manual criada
   */
  createSale: async (payload: ManualSalePayload): Promise<ManualSale> => {
    const { data } = await api.post<ManualSale>('/admin/finance/sales', payload);
    return data;
  },

  /**
   * Atualiza uma venda manual existente.
   *
   * @param saleId identificador da venda
   * @param payload novos dados da venda
   * @returns venda manual atualizada
   */
  updateSale: async (saleId: string, payload: ManualSalePayload): Promise<ManualSale> => {
    const { data } = await api.put<ManualSale>(`/admin/finance/sales/${saleId}`, payload);
    return data;
  },

  /**
   * Exclui uma venda manual (e estorna estoque no servidor quando aplicável).
   *
   * @param saleId identificador da venda a excluir
   * @returns promessa resolvida após a exclusão
   */
  deleteSale: async (saleId: string): Promise<void> => {
    await api.delete(`/admin/finance/sales/${saleId}`);
  },

  /**
   * Lista as despesas operacionais paginadas com filtros opcionais.
   *
   * @param params filtros de página, período, origem e busca textual
   * @returns página de despesas registradas
   */
  listExpenses: async (params?: FinanceListParams): Promise<FinancePage<Expense>> => {
    const { data } = await api.get<FinancePage<Expense>>('/admin/finance/expenses', { params });
    return data;
  },

  /**
   * Registra uma nova despesa operacional.
   *
   * @param payload dados da despesa
   * @returns despesa criada
   */
  createExpense: async (payload: ExpensePayload): Promise<Expense> => {
    const { data } = await api.post<Expense>('/admin/finance/expenses', payload);
    return data;
  },

  /**
   * Atualiza uma despesa operacional existente.
   *
   * @param expenseId identificador da despesa
   * @param payload novos dados da despesa
   * @returns despesa atualizada
   */
  updateExpense: async (expenseId: string, payload: ExpensePayload): Promise<Expense> => {
    const { data } = await api.put<Expense>(`/admin/finance/expenses/${expenseId}`, payload);
    return data;
  },

  /**
   * Exclui uma despesa operacional.
   *
   * @param expenseId identificador da despesa a excluir
   * @returns promessa resolvida após a exclusão
   */
  deleteExpense: async (expenseId: string): Promise<void> => {
    await api.delete(`/admin/finance/expenses/${expenseId}`);
  },

  /**
   * Lista todas as origens/canais de venda e despesa cadastradas.
   *
   * @returns lista de origens em ordem alfabética
   */
  listOrigins: async (): Promise<SalesOrigin[]> => {
    const { data } = await api.get<SalesOrigin[]>('/admin/finance/origins');
    return data;
  },

  /**
   * Cria uma nova origem de venda ou despesa.
   *
   * @param payload nome e estado ativo da origem
   * @returns origem criada
   */
  createOrigin: async (payload: SalesOriginPayload): Promise<SalesOrigin> => {
    const { data } = await api.post<SalesOrigin>('/admin/finance/origins', payload);
    return data;
  },

  /**
   * Atualiza uma origem existente.
   *
   * @param originId identificador da origem
   * @param payload novos dados da origem
   * @returns origem atualizada
   */
  updateOrigin: async (originId: string, payload: SalesOriginPayload): Promise<SalesOrigin> => {
    const { data } = await api.put<SalesOrigin>(`/admin/finance/origins/${originId}`, payload);
    return data;
  },

  /**
   * Remove uma origem que não esteja vinculada a vendas ou despesas.
   *
   * @param originId identificador da origem
   * @returns promessa resolvida após a exclusão
   */
  deleteOrigin: async (originId: string): Promise<void> => {
    await api.delete(`/admin/finance/origins/${originId}`);
  },

  /**
   * Lê o custo vigente e o lucro no preço atual das variantes informadas.
   *
   * @param variantIds variantes do catálogo (até 100)
   * @returns uma linha por variante, com ou sem custo
   */
  listProductCosts: async (variantIds: string[]): Promise<ProductCostRow[]> => {
    if (variantIds.length === 0) {
      return [];
    }
    const { data } = await api.get<ProductCostRow[]>('/admin/finance/product-costs', {
      params: { variantIds: variantIds.join(',') }
    });
    return data;
  },

  /**
   * Lista os produtos ativos que ainda não têm custo.
   *
   * @returns produtos sem custo
   */
  listProductsWithoutCost: async (): Promise<ProductCostRow[]> => {
    const { data } = await api.get<ProductCostRow[]>('/admin/finance/product-costs/missing');
    return data;
  },

  /**
   * Define o custo de um produto (produção pela ficha ou revenda pela compra).
   * Não altera o preço do produto.
   *
   * @param variantId variante do catálogo
   * @param payload tipo e valores do custo
   * @returns produto com custo e lucro no preço atual
   */
  saveProductCost: async (variantId: string, payload: ProductCostPayload): Promise<ProductCostRow> => {
    const { data } = await api.put<ProductCostRow>(`/admin/finance/product-costs/${variantId}`, payload);
    return data;
  },

  /**
   * Lê o histórico de custos de um produto.
   *
   * @param variantId variante do catálogo
   * @returns registros do mais antigo ao mais novo
   */
  getProductCostHistory: async (variantId: string): Promise<ProductCostHistoryEntry[]> => {
    const { data } = await api.get<ProductCostHistoryEntry[]>(`/admin/finance/product-costs/${variantId}/history`);
    return data;
  },

  /**
   * Busca variantes do catálogo para preencher o formulário de venda manual.
   *
   * @param query termo de busca por título, cor, tamanho ou SKU
   * @returns lista simplificada de opções de catálogo
   */
  searchCatalogOptions: async (query: string): Promise<FinanceProductOption[]> => {
    const trimmedQuery = query.trim();
    const { data } = await api.get<CatalogVariantApiPage | CatalogVariantApiItem[]>('/products/variants', {
      params: {
        q: trimmedQuery || undefined,
        page: 0,
        size: 12
      }
    });
    const items = Array.isArray(data) ? data : (data.content ?? []);
    return items.map(mapCatalogVariant);
  },

  /**
   * Lista as variantes publicadas no site com saldo de estoque e paginação.
   *
   * @param query termo de busca por título, cor, tamanho ou SKU
   * @param page número da página (base zero)
   * @param size quantidade de itens por página
   * @returns página normalizada de opções de catálogo
   */
  listCatalogVariants: async (
    query: string,
    page: number,
    size: number
  ): Promise<FinancePage<FinanceProductOption>> => {
    const trimmedQuery = query.trim();
    const { data } = await api.get<CatalogVariantApiPage>('/products/variants', {
      params: {
        q: trimmedQuery || undefined,
        page,
        size
      }
    });
    const content = (data.content ?? []).map(mapCatalogVariant);
    return {
      content,
      totalElements: data.totalElements ?? content.length,
      totalPages: data.totalPages ?? 1,
      number: data.number ?? page,
      size: data.size ?? size,
      first: data.first ?? true,
      last: data.last ?? true
    };
  },

  /**
   * Ajusta o saldo de uma variante publicada no site via InventoryController.
   *
   * @param variantId identificador da variante do catálogo
   * @param movementType tipo de ajuste ('IN' ou 'OUT')
   * @param quantity quantidade positiva a somar ou subtrair
   * @param reason motivo do ajuste
   * @returns promessa resolvida após gravar a movimentação
   */
  adjustCatalogVariantStock: async (
    variantId: string,
    movementType: 'IN' | 'OUT',
    quantity: number,
    reason: string
  ): Promise<void> => {
    await api.post(`/inventory/${variantId}`, {
      type: movementType,
      quantity,
      reason
    });
  },

  /**
   * Lista todos os insumos cadastrados em ordem alfabética.
   *
   * @returns lista de insumos
   */
  listSupplies: async (): Promise<Supply[]> => {
    const { data } = await api.get<Supply[]>('/admin/finance/supplies');
    return data;
  },

  /**
   * Cadastra um novo insumo de produção.
   *
   * @param payload dados do insumo
   * @returns insumo criado
   */
  createSupply: async (payload: SupplyPayload): Promise<Supply> => {
    const { data } = await api.post<Supply>('/admin/finance/supplies', payload);
    return data;
  },

  /**
   * Atualiza os dados de um insumo existente.
   *
   * @param supplyId identificador do insumo
   * @param payload novos dados do insumo
   * @returns insumo atualizado
   */
  updateSupply: async (supplyId: string, payload: SupplyPayload): Promise<Supply> => {
    const { data } = await api.put<Supply>(`/admin/finance/supplies/${supplyId}`, payload);
    return data;
  },

  /**
   * Exclui um insumo não utilizado em fichas técnicas.
   *
   * @param supplyId identificador do insumo
   * @returns promessa resolvida após a exclusão
   */
  deleteSupply: async (supplyId: string): Promise<void> => {
    await api.delete(`/admin/finance/supplies/${supplyId}`);
  },

  /**
   * Lista todas as fichas técnicas de precificação cadastradas.
   *
   * @returns lista de fichas com preço sugerido calculado
   */
  listRecipes: async (): Promise<PricingRecipe[]> => {
    const { data } = await api.get<PricingRecipe[]>('/admin/finance/recipes');
    return data;
  },

  /**
   * Simula a composição de custos e o preço sugerido sem gravar no servidor.
   *
   * @param payload parâmetros da ficha técnica
   * @returns resultado detalhado da simulação
   */
  simulateRecipe: async (payload: PricingRecipePayload): Promise<PricingRecipe> => {
    const { data } = await api.post<PricingRecipe>('/admin/finance/recipes/simulate', payload);
    return data;
  },

  /**
   * Cria uma nova ficha técnica de precificação.
   *
   * @param payload dados da ficha
   * @returns ficha criada
   */
  createRecipe: async (payload: PricingRecipePayload): Promise<PricingRecipe> => {
    const { data } = await api.post<PricingRecipe>('/admin/finance/recipes', payload);
    return data;
  },

  /**
   * Atualiza uma ficha técnica existente.
   *
   * @param recipeId identificador da ficha
   * @param payload novos dados da ficha
   * @returns ficha atualizada
   */
  updateRecipe: async (recipeId: string, payload: PricingRecipePayload): Promise<PricingRecipe> => {
    const { data } = await api.put<PricingRecipe>(`/admin/finance/recipes/${recipeId}`, payload);
    return data;
  },

  /**
   * Exclui uma ficha técnica de precificação.
   *
   * @param recipeId identificador da ficha
   * @returns promessa resolvida após a exclusão
   */
  deleteRecipe: async (recipeId: string): Promise<void> => {
    await api.delete(`/admin/finance/recipes/${recipeId}`);
  },

  /**
   * Lista os canais de venda com as taxas praticadas em cada um.
   *
   * @returns lista de canais de venda
   */
  listSalesChannels: async (): Promise<SalesChannel[]> => {
    const { data } = await api.get<SalesChannel[]>('/admin/finance/sales-channels');
    return data;
  },

  /**
   * Cadastra um novo canal de venda com suas taxas.
   *
   * @param payload dados do canal e das taxas
   * @returns canal criado
   */
  createSalesChannel: async (payload: SalesChannelPayload): Promise<SalesChannel> => {
    const { data } = await api.post<SalesChannel>('/admin/finance/sales-channels', payload);
    return data;
  },

  /**
   * Atualiza um canal de venda e substitui a lista de suas taxas.
   *
   * @param channelId identificador do canal
   * @param payload novos dados do canal
   * @returns canal atualizado
   */
  updateSalesChannel: async (channelId: string, payload: SalesChannelPayload): Promise<SalesChannel> => {
    const { data } = await api.put<SalesChannel>(`/admin/finance/sales-channels/${channelId}`, payload);
    return data;
  },

  /**
   * Exclui um canal de venda e suas taxas.
   *
   * @param channelId identificador do canal
   * @returns promessa resolvida após a exclusão
   */
  deleteSalesChannel: async (channelId: string): Promise<void> => {
    await api.delete(`/admin/finance/sales-channels/${channelId}`);
  },

  /**
   * Lê as taxas fixas da empresa usadas na precificação.
   *
   * @returns configuração vigente
   */
  getPricingSettings: async (): Promise<PricingSettings> => {
    const { data } = await api.get<PricingSettings>('/admin/finance/pricing-settings');
    return data;
  },

  /**
   * Atualiza as taxas fixas da empresa usadas na precificação.
   *
   * @param payload novos valores das taxas
   * @returns configuração atualizada
   */
  updatePricingSettings: async (payload: PricingSettingsPayload): Promise<PricingSettings> => {
    const { data } = await api.put<PricingSettings>('/admin/finance/pricing-settings', payload);
    return data;
  },

  /**
   * Lista todos os itens avulsos de estoque cadastrados.
   *
   * @returns lista de itens avulsos
   */
  listStockItems: async (): Promise<StockItem[]> => {
    const { data } = await api.get<StockItem[]>('/admin/finance/stock-items');
    return data;
  },

  /**
   * Cria um novo item avulso de estoque.
   *
   * @param payload dados do item
   * @returns item criado
   */
  createStockItem: async (payload: StockItemPayload): Promise<StockItem> => {
    const { data } = await api.post<StockItem>('/admin/finance/stock-items', payload);
    return data;
  },

  /**
   * Atualiza os dados cadastrais de um item avulso.
   *
   * @param stockItemId identificador do item
   * @param payload novos dados cadastrais
   * @returns item atualizado
   */
  updateStockItem: async (stockItemId: string, payload: StockItemPayload): Promise<StockItem> => {
    const { data } = await api.put<StockItem>(`/admin/finance/stock-items/${stockItemId}`, payload);
    return data;
  },

  /**
   * Remove um item avulso de estoque.
   *
   * @param stockItemId identificador do item
   * @returns promessa resolvida após a exclusão
   */
  deleteStockItem: async (stockItemId: string): Promise<void> => {
    await api.delete(`/admin/finance/stock-items/${stockItemId}`);
  },

  /**
   * Registra entrada, saída ou ajuste de saldo em um item avulso.
   *
   * @param stockItemId identificador do item
   * @param payload dados da movimentação
   * @returns item atualizado após a movimentação
   */
  addStockMovement: async (stockItemId: string, payload: StockMovementPayload): Promise<StockItem> => {
    const { data } = await api.post<StockItem>(`/admin/finance/stock-items/${stockItemId}/movements`, payload);
    return data;
  },

  /**
   * Lista o histórico de movimentações de um item avulso.
   *
   * @param stockItemId identificador do item
   * @returns lista de movimentações em ordem decrescente
   */
  listStockMovements: async (stockItemId: string): Promise<StockMovement[]> => {
    const { data } = await api.get<StockMovement[]>(`/admin/finance/stock-items/${stockItemId}/movements`);
    return data;
  }
};
