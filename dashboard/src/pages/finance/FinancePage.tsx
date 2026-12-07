import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Calculator, Coins, Layers, Package, Store, Wallet } from 'lucide-react';
import { FinanceOverviewTab } from '../../components/finance/FinanceOverviewTab';
import { PricingTab } from '../../components/finance/PricingTab';
import { ProductCostsTab } from '../../components/finance/ProductCostsTab';
import { SaleModal } from '../../components/finance/SaleModal';
import { InvoiceEmissionModal } from '../../components/fiscal/InvoiceEmissionModal';
import { ExpenseModal } from '../../components/finance/ExpenseModal';
import { StockTab } from '../../components/finance/StockTab';
import { SuppliesTab } from '../../components/finance/SuppliesTab';
import { SalesChannelsTab } from '../../components/finance/SalesChannelsTab';
import { useToast } from '../../context/ToastContext';
import { FinanceService } from '../../services/FinanceService';
import type {
  Expense,
  FinancePage as FinancePageResult,
  FinancePeriod,
  FinanceProductOption,
  FinanceSummary,
  ManualSale,
  PricingRecipe,
  PricingSettings,
  SalesChannel,
  SalesOrigin,
  StockItem,
  Supply
} from '../../types/finance';

export type FinanceTabKey = 'financeiro' | 'custos' | 'estoque' | 'precificacao' | 'insumos' | 'canais';

const FINANCE_TABS: ReadonlyArray<{ key: FinanceTabKey; label: string; icon: typeof Wallet }> = [
  { key: 'financeiro', label: 'Financeiro', icon: Wallet },
  { key: 'custos', label: 'Custos dos produtos', icon: Coins },
  { key: 'estoque', label: 'Estoque', icon: Package },
  { key: 'precificacao', label: 'Precificação', icon: Calculator },
  { key: 'insumos', label: 'Insumos', icon: Layers },
  { key: 'canais', label: 'Canais de Venda', icon: Store }
];

interface ApiConflictError {
  response?: {
    data?: {
      detail?: string;
      message?: string;
    };
  };
}

/**
 * Converte o parâmetro `tab` da URL em uma chave de aba válida.
 *
 * @param tabParam valor lido da query string
 * @returns chave válida da aba do módulo financeiro
 */
function resolveTabKey(tabParam: string | null): FinanceTabKey {
  if (
    tabParam === 'custos' ||
    tabParam === 'estoque' ||
    tabParam === 'precificacao' ||
    tabParam === 'insumos' ||
    tabParam === 'canais'
  ) {
    return tabParam;
  }
  return 'financeiro';
}

/**
 * Página unificada de Controle Financeiro, Estoque, Precificação, Canais de Venda e Insumos.
 *
 * @returns página completa com abas navegáveis sem recarregamento
 */
export function FinancePage() {
  const { addToast } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const activeTab = resolveTabKey(searchParams.get('tab'));

  const [period, setPeriod] = useState<FinancePeriod>('30d');
  const [originFilter, setOriginFilter] = useState('');
  const [searchFilter, setSearchFilter] = useState('');
  const [salesPageNumber, setSalesPageNumber] = useState(0);
  const [expensesPageNumber, setExpensesPageNumber] = useState(0);

  const [summary, setSummary] = useState<FinanceSummary | null>(null);
  const [salesPage, setSalesPage] = useState<FinancePageResult<ManualSale> | null>(null);
  const [expensesPage, setExpensesPage] = useState<FinancePageResult<Expense> | null>(null);
  const [origins, setOrigins] = useState<SalesOrigin[]>([]);
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  const [supplies, setSupplies] = useState<Supply[]>([]);
  const [suppliesLoading, setSuppliesLoading] = useState(false);
  const [suppliesError, setSuppliesError] = useState<string | null>(null);

  const [recipes, setRecipes] = useState<PricingRecipe[]>([]);
  const [recipesLoading, setRecipesLoading] = useState(false);
  const [recipesError, setRecipesError] = useState<string | null>(null);

  const [stockItems, setStockItems] = useState<StockItem[]>([]);
  const [stockLoading, setStockLoading] = useState(false);
  const [stockError, setStockError] = useState<string | null>(null);

  const [salesChannels, setSalesChannels] = useState<SalesChannel[]>([]);
  const [channelsLoading, setChannelsLoading] = useState(false);
  const [channelsError, setChannelsError] = useState<string | null>(null);

  const [pricingSettings, setPricingSettings] = useState<PricingSettings | null>(null);
  const [pricingSettingsLoading, setPricingSettingsLoading] = useState(false);
  const [pricingSettingsError, setPricingSettingsError] = useState<string | null>(null);

  const [catalogPage, setCatalogPage] = useState<FinancePageResult<FinanceProductOption> | null>(null);
  const [catalogLoading, setCatalogLoading] = useState(false);
  const [catalogError, setCatalogError] = useState<string | null>(null);
  const [catalogSearch, setCatalogSearch] = useState('');
  const [catalogPageNumber, setCatalogPageNumber] = useState(0);

  const [saleModalOpen, setSaleModalOpen] = useState(false);
  const [editingSale, setEditingSale] = useState<ManualSale | null>(null);
  const [invoiceSale, setInvoiceSale] = useState<ManualSale | null>(null);
  const [expenseModalOpen, setExpenseModalOpen] = useState(false);
  const [editingExpense, setEditingExpense] = useState<Expense | null>(null);

  /**
   * Carrega resumo, vendas, despesas, origens e configurações financeiras.
   */
  const loadFinanceData = useCallback(async () => {
    setLoading(true);
    setErrorMessage(null);
    try {
      const listQuery = {
        originId: originFilter || undefined,
        q: searchFilter.trim() || undefined
      };
      const summaryRequest = originFilter
        ? FinanceService.getSummary(period, originFilter)
        : FinanceService.getSummary(period);
      const [summaryData, salesData, expensesData, originsData] = await Promise.all([
        summaryRequest,
        FinanceService.listSales({ ...listQuery, page: salesPageNumber, size: 10 }),
        FinanceService.listExpenses({ ...listQuery, page: expensesPageNumber, size: 10 }),
        FinanceService.listOrigins()
      ]);
      setSummary(summaryData);
      setSalesPage(salesData);
      setExpensesPage(expensesData);
      setOrigins(originsData);
    } catch {
      setErrorMessage('Não foi possível carregar os dados financeiros.');
    } finally {
      setLoading(false);
    }
  }, [period, originFilter, searchFilter, salesPageNumber, expensesPageNumber]);

  useEffect(() => {
    loadFinanceData();
  }, [loadFinanceData]);

  /**
   * Carrega os insumos usados na precificação e no cadastro de insumos.
   */
  const loadSupplies = useCallback(async () => {
    setSuppliesLoading(true);
    setSuppliesError(null);
    try {
      setSupplies(await FinanceService.listSupplies());
    } catch {
      setSuppliesError('Não foi possível carregar os insumos.');
    } finally {
      setSuppliesLoading(false);
    }
  }, []);

  /**
   * Carrega as fichas técnicas de precificação.
   */
  const loadRecipes = useCallback(async () => {
    setRecipesLoading(true);
    setRecipesError(null);
    try {
      setRecipes(await FinanceService.listRecipes());
    } catch {
      setRecipesError('Não foi possível carregar as fichas de precificação.');
    } finally {
      setRecipesLoading(false);
    }
  }, []);

  /**
   * Carrega os itens avulsos de estoque.
   */
  const loadStockItems = useCallback(async () => {
    setStockLoading(true);
    setStockError(null);
    try {
      setStockItems(await FinanceService.listStockItems());
    } catch {
      setStockError('Não foi possível carregar os itens de estoque.');
    } finally {
      setStockLoading(false);
    }
  }, []);

  /**
   * Carrega os canais de venda com as taxas praticadas.
   */
  const loadSalesChannels = useCallback(async () => {
    setChannelsLoading(true);
    setChannelsError(null);
    try {
      setSalesChannels(await FinanceService.listSalesChannels());
    } catch {
      setChannelsError('Não foi possível carregar os canais de venda.');
    } finally {
      setChannelsLoading(false);
    }
  }, []);

  /**
   * Carrega as taxas fixas da empresa usadas na precificação.
   */
  const loadPricingSettings = useCallback(async () => {
    setPricingSettingsLoading(true);
    setPricingSettingsError(null);
    try {
      setPricingSettings(await FinanceService.getPricingSettings());
    } catch {
      setPricingSettingsError('Não foi possível carregar as taxas da empresa.');
    } finally {
      setPricingSettingsLoading(false);
    }
  }, []);

  /**
   * Carrega a página atual das variantes publicadas no site.
   */
  const loadCatalogVariants = useCallback(async () => {
    setCatalogLoading(true);
    setCatalogError(null);
    try {
      setCatalogPage(await FinanceService.listCatalogVariants(catalogSearch, catalogPageNumber, 10));
    } catch {
      setCatalogError('Não foi possível carregar o estoque do site.');
    } finally {
      setCatalogLoading(false);
    }
  }, [catalogSearch, catalogPageNumber]);

  useEffect(() => {
    if (activeTab === 'insumos') {
      loadSupplies();
    }
  }, [activeTab, loadSupplies]);

  useEffect(() => {
    if (activeTab === 'precificacao') {
      loadSupplies();
      loadRecipes();
      loadPricingSettings();
    }
  }, [activeTab, loadSupplies, loadRecipes, loadPricingSettings]);

  useEffect(() => {
    if (activeTab === 'canais') {
      loadSalesChannels();
      loadPricingSettings();
    }
  }, [activeTab, loadSalesChannels, loadPricingSettings]);

  useEffect(() => {
    if (activeTab === 'financeiro') {
      // Canais alimentam a ligação "origem → canal com taxas" do painel de origens.
      loadSalesChannels();
    }
  }, [activeTab, loadSalesChannels]);

  useEffect(() => {
    if (activeTab === 'estoque') {
      loadStockItems();
      loadCatalogVariants();
    }
  }, [activeTab, loadStockItems, loadCatalogVariants]);

  /**
   * Atualiza a aba ativa mantendo o estado sincronizado com a URL.
   *
   * @param nextTab aba selecionada pelo usuário
   */
  const handleSelectTab = (nextTab: FinanceTabKey) => {
    setSearchParams({ tab: nextTab });
  };

  /**
   * Atualiza o filtro de origem reiniciando a paginação das listas.
   *
   * @param nextOriginId identificador da origem ou string vazia
   */
  const handleOriginFilterChange = (nextOriginId: string) => {
    setOriginFilter(nextOriginId);
    setSalesPageNumber(0);
    setExpensesPageNumber(0);
  };

  /**
   * Atualiza o filtro textual reiniciando a paginação das listas.
   *
   * @param nextSearch texto digitado para filtro
   */
  const handleSearchFilterChange = (nextSearch: string) => {
    setSearchFilter(nextSearch);
    setSalesPageNumber(0);
    setExpensesPageNumber(0);
  };

  /**
   * Atualiza a busca de variantes do site reiniciando a paginação.
   *
   * @param nextSearch termo digitado
   */
  const handleCatalogSearchChange = (nextSearch: string) => {
    setCatalogSearch(nextSearch);
    setCatalogPageNumber(0);
  };

  /**
   * Exclui uma venda manual e atualiza o painel financeiro.
   *
   * @param sale venda manual selecionada
   */
  const handleDeleteSale = async (sale: ManualSale) => {
    try {
      await FinanceService.deleteSale(sale.id);
      addToast('Venda removida com sucesso.', 'success');
      await loadFinanceData();
    } catch {
      addToast('Não foi possível remover a venda.', 'error');
    }
  };

  /**
   * Exclui uma despesa e atualiza o painel financeiro.
   *
   * @param expense despesa selecionada
   */
  const handleDeleteExpense = async (expense: Expense) => {
    try {
      await FinanceService.deleteExpense(expense.id);
      addToast('Despesa removida com sucesso.', 'success');
      await loadFinanceData();
    } catch {
      addToast('Não foi possível remover a despesa.', 'error');
    }
  };

  /**
   * Liga (ou desliga) uma origem a um canal de venda com taxas.
   *
   * @param origin origem selecionada
   * @param channelId canal escolhido ou nulo para remover
   */
  const handleLinkOriginChannel = async (origin: SalesOrigin, channelId: string | null) => {
    try {
      await FinanceService.updateOrigin(origin.id, { name: origin.name, active: origin.active, channelId });
      addToast(channelId ? 'Canal ligado à origem.' : 'Canal removido da origem.', 'success');
      await loadFinanceData();
    } catch (error) {
      const apiError = error as ApiConflictError;
      addToast(apiError.response?.data?.detail || 'Não foi possível atualizar a origem.', 'error');
    }
  };

  /**
   * Cria uma nova origem financeira.
   *
   * @param name nome da origem
   */
  const handleCreateOrigin = async (name: string) => {
    try {
      await FinanceService.createOrigin({ name, active: true });
      addToast('Origem criada com sucesso.', 'success');
      await loadFinanceData();
    } catch (error) {
      const apiError = error as ApiConflictError;
      addToast(apiError.response?.data?.detail || 'Não foi possível criar a origem.', 'error');
    }
  };

  /**
   * Exclui uma origem financeira que não esteja em uso.
   *
   * @param origin origem selecionada
   */
  const handleDeleteOrigin = async (origin: SalesOrigin) => {
    try {
      await FinanceService.deleteOrigin(origin.id);
      addToast('Origem removida com sucesso.', 'success');
      await loadFinanceData();
    } catch (error) {
      const apiError = error as ApiConflictError;
      addToast(apiError.response?.data?.detail || 'Não foi possível remover esta origem.', 'error');
    }
  };

  /**
   * Exclui um insumo que não esteja em uso em fichas técnicas.
   *
   * @param supply insumo selecionado
   */
  const handleDeleteSupply = async (supply: Supply) => {
    try {
      await FinanceService.deleteSupply(supply.id);
      addToast('Insumo removido com sucesso.', 'success');
      await loadSupplies();
    } catch (error) {
      const apiError = error as ApiConflictError;
      addToast(apiError.response?.data?.detail || 'Não foi possível remover o insumo.', 'error');
    }
  };

  /**
   * Exclui uma ficha técnica de precificação.
   *
   * @param recipe ficha selecionada
   */
  const handleDeleteRecipe = async (recipe: PricingRecipe) => {
    if (!recipe.id) return;
    try {
      await FinanceService.deleteRecipe(recipe.id);
      addToast('Ficha removida com sucesso.', 'success');
      await loadRecipes();
    } catch (error) {
      const apiError = error as ApiConflictError;
      addToast(apiError.response?.data?.detail || 'Não foi possível remover a ficha.', 'error');
    }
  };

  /**
   * Exclui um item avulso de estoque e suas movimentações.
   *
   * @param item item de estoque selecionado
   */
  const handleDeleteStockItem = async (item: StockItem) => {
    try {
      await FinanceService.deleteStockItem(item.id);
      addToast('Item de estoque removido com sucesso.', 'success');
      await loadStockItems();
    } catch (error) {
      const apiError = error as ApiConflictError;
      addToast(apiError.response?.data?.detail || 'Não foi possível remover o item de estoque.', 'error');
    }
  };

  /**
   * Exclui um canal de venda e suas taxas.
   *
   * @param channel canal de venda selecionado
   */
  const handleDeleteSalesChannel = async (channel: SalesChannel) => {
    try {
      await FinanceService.deleteSalesChannel(channel.id);
      addToast('Canal de venda removido com sucesso.', 'success');
      await loadSalesChannels();
    } catch (error) {
      const apiError = error as ApiConflictError;
      addToast(apiError.response?.data?.detail || 'Não foi possível remover o canal de venda.', 'error');
    }
  };

  /**
   * Atualiza as taxas fixas da empresa e recarrega a configuração vigente.
   *
   * @param updatedSettings configuração salva no servidor
   */
  const handleSavePricingSettings = (updatedSettings: PricingSettings) => {
    setPricingSettings(updatedSettings);
    addToast('Taxas da empresa atualizadas.', 'success');
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-gray-800">Financeiro &amp; Operação</h1>
        <p className="text-sm text-gray-500">
          Controle de vendas externas, vendas do site, despesas, estoque, precificação, insumos e canais de venda.
        </p>
      </div>

      {/* Navegação por abas */}
      <div className="border-b border-gray-200">
        <nav className="-mb-px flex gap-2 overflow-x-auto" aria-label="Abas do módulo financeiro">
          {FINANCE_TABS.map((tab) => {
            const Icon = tab.icon;
            const selected = activeTab === tab.key;
            return (
              <button
                key={tab.key}
                type="button"
                role="tab"
                aria-selected={selected}
                onClick={() => handleSelectTab(tab.key)}
                className={`inline-flex min-h-[44px] items-center gap-2 whitespace-nowrap border-b-2 px-4 py-2 text-sm font-medium transition-colors ${
                  selected
                    ? 'border-indigo-600 bg-indigo-50/50 text-indigo-700'
                    : 'border-transparent text-gray-500 hover:border-gray-300 hover:text-gray-700'
                }`}
              >
                <Icon className="h-4 w-4" />
                {tab.label}
              </button>
            );
          })}
        </nav>
      </div>

      {activeTab === 'financeiro' && (
        <FinanceOverviewTab
          period={period}
          onChangePeriod={setPeriod}
          summary={summary}
          salesPage={salesPage}
          expensesPage={expensesPage}
          origins={origins}
          channels={salesChannels}
          originFilter={originFilter}
          onChangeOriginFilter={handleOriginFilterChange}
          searchFilter={searchFilter}
          onChangeSearchFilter={handleSearchFilterChange}
          loading={loading}
          errorMessage={errorMessage}
          onRetry={loadFinanceData}
          onOpenNewSale={() => {
            setEditingSale(null);
            setSaleModalOpen(true);
          }}
          onEditSale={(sale) => {
            setEditingSale(sale);
            setSaleModalOpen(true);
          }}
          onDeleteSale={handleDeleteSale}
          onEmitInvoice={setInvoiceSale}
          onOpenNewExpense={() => {
            setEditingExpense(null);
            setExpenseModalOpen(true);
          }}
          onEditExpense={(expense) => {
            setEditingExpense(expense);
            setExpenseModalOpen(true);
          }}
          onDeleteExpense={handleDeleteExpense}
          onLinkOriginChannel={handleLinkOriginChannel}
          onOpenProductCosts={() => handleSelectTab('custos')}
          onCreateOrigin={handleCreateOrigin}
          onDeleteOrigin={handleDeleteOrigin}
          onSalesPageChange={setSalesPageNumber}
          onExpensesPageChange={setExpensesPageNumber}
        />
      )}

      {activeTab === 'custos' && <ProductCostsTab />}

      {activeTab === 'estoque' && (
        <StockTab
          stockItems={stockItems}
          stockLoading={stockLoading}
          stockError={stockError}
          onRetryStock={loadStockItems}
          onRefreshStock={loadStockItems}
          onDeleteStockItem={handleDeleteStockItem}
          catalogPage={catalogPage}
          catalogLoading={catalogLoading}
          catalogError={catalogError}
          catalogSearch={catalogSearch}
          onChangeCatalogSearch={handleCatalogSearchChange}
          onChangeCatalogPage={setCatalogPageNumber}
          onRefreshCatalog={loadCatalogVariants}
        />
      )}

      {activeTab === 'precificacao' && (
        <PricingTab
          recipes={recipes}
          supplies={supplies}
          loading={recipesLoading}
          errorMessage={recipesError}
          defaultMarginPercent={pricingSettings?.defaultMarginPercent}
          onRetry={loadRecipes}
          onRefresh={loadRecipes}
          onDelete={handleDeleteRecipe}
        />
      )}

      {activeTab === 'canais' && (
        <SalesChannelsTab
          channels={salesChannels}
          settings={pricingSettings}
          loading={channelsLoading || pricingSettingsLoading}
          errorMessage={channelsError ?? pricingSettingsError}
          onRetry={() => {
            loadSalesChannels();
            loadPricingSettings();
          }}
          onRefresh={loadSalesChannels}
          onDelete={handleDeleteSalesChannel}
          onSettingsSaved={handleSavePricingSettings}
        />
      )}

      {activeTab === 'insumos' && (
        <SuppliesTab
          supplies={supplies}
          loading={suppliesLoading}
          errorMessage={suppliesError}
          onRetry={loadSupplies}
          onRefresh={loadSupplies}
          onDelete={handleDeleteSupply}
        />
      )}

      {invoiceSale && (
        <InvoiceEmissionModal
          isOpen
          sourceType="MANUAL_SALE"
          sourceId={invoiceSale.id}
          onClose={() => setInvoiceSale(null)}
          onAuthorized={(invoice) => addToast(`NF-e nº ${invoice.invoiceNumber} autorizada.`, 'success')}
        />
      )}
      <SaleModal
        isOpen={saleModalOpen}
        onClose={() => setSaleModalOpen(false)}
        origins={origins}
        initialSale={editingSale}
        onSaved={async () => {
          addToast(editingSale ? 'Venda atualizada com sucesso.' : 'Venda registrada com sucesso.', 'success');
          await loadFinanceData();
        }}
      />

      <ExpenseModal
        isOpen={expenseModalOpen}
        onClose={() => setExpenseModalOpen(false)}
        origins={origins}
        initialExpense={editingExpense}
        onSaved={async () => {
          addToast(editingExpense ? 'Despesa atualizada com sucesso.' : 'Despesa registrada com sucesso.', 'success');
          await loadFinanceData();
        }}
      />
    </div>
  );
}
