import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ProductService } from '../../services/ProductService';
import type { Product } from '../../types/product';
import { Package, Plus, Search, Edit, Trash2, Bell, Power } from 'lucide-react';
import { StockAlertService, type StockAlertSettings } from '../../services/StockAlertService';
import { calculatePriority, STOCK_COLORS, type ColorPreset } from '../../hooks/useStockAlerts';
import clsx from 'clsx';
import Skeleton from '../../components/ui/Skeleton';
import { getImageUrl } from '../../utils/imageUtils';

export function ProductsPage() {
  const [products, setProducts] = useState<Product[]>([]);
  const [loading, setLoading] = useState(true);

  // Pagination State
  const [page, setPage] = useState(0);
  const [hasMore, setHasMore] = useState(true);
  const [isFetchingNextPage, setIsFetchingNextPage] = useState(false);

  // Filters State
  const [searchTerm, setSearchTerm] = useState('');
  const [debouncedSearch, setDebouncedSearch] = useState('');
  const [stockSort, setStockSort] = useState<'none' | 'asc' | 'desc'>('none');
  const [stockFilter, setStockFilter] = useState<'all' | 'out' | 'low'>('all');

  const [displayMode, setDisplayMode] = useState<'product' | 'variant'>('product');

  const [alertSettings, setAlertSettings] = useState<StockAlertSettings | null>(null);
  const navigate = useNavigate();

  // Debounce effect for search
  useEffect(() => {
    const handler = setTimeout(() => {
      setDebouncedSearch(searchTerm);
    }, 400);
    return () => clearTimeout(handler);
  }, [searchTerm]);

  useEffect(() => {
    StockAlertService.getSettings()
      .then(setAlertSettings)
      .catch(console.error);
  }, []);

  // Fetch when filters change
  useEffect(() => {
    loadProducts(0, true);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [debouncedSearch, stockFilter, stockSort, displayMode]);

  /**
   * Fetches paginated products from the backend API.
   * @param pageNumber - The page to load.
   * @param reset - If true, replaces previous products, else appends.
   */
  const loadProducts = async (pageNumber: number = 0, reset: boolean = false) => {
    try {
      if (reset) {
        setLoading(true);
      } else {
        setIsFetchingNextPage(true);
      }

      const data = await ProductService.getAll({
        page: pageNumber,
        size: 20,
        q: debouncedSearch,
        stockFilter: stockFilter !== 'all' ? stockFilter : undefined,
        stockSort: stockSort !== 'none' ? stockSort : undefined,
        displayMode: displayMode
      });

      setProducts(prev => reset ? data.content : [...prev, ...data.content]);
      setHasMore(pageNumber + 1 < data.totalPages);
      setPage(pageNumber);
    } catch (error) {
      console.error('Error loading products', error);
      if (reset) setProducts([]);
    } finally {
      setLoading(false);
      setIsFetchingNextPage(false);
    }
  };

  /**
   * Handler for infinite scroll intersection
   */
  const handleScroll = (event: React.UIEvent<HTMLDivElement>) => {
    const { scrollTop, clientHeight, scrollHeight } = event.currentTarget;
    if (scrollHeight - scrollTop <= clientHeight + 50) {
      if (!isFetchingNextPage && !loading && hasMore) {
        loadProducts(page + 1, false);
      }
    }
  };

  /**
   * Toggles the stock alert setting for a specific product.
   * Expects: string id - The unique identifier of the product.
   * Returns: Promise<void> - Flashes alert state and updates the UI.
   */
  const handleToggleAlert = async (id: string) => {
    try {
      // Now we wait for the API to confirm before updating local state
      await ProductService.toggleAlert(id);

      setProducts(prevProducts => prevProducts.map(productItem =>
        productItem.id === id ? { ...productItem, alertEnabled: !productItem.alertEnabled } : productItem
      ));
    } catch (error: unknown) {
      console.error('Error updating alert', error);
      const axiosError = error as { response?: { status?: number } };
      if (axiosError.response?.status === 404) {
        alert('Produto não encontrado ou funcionalidade indisponível.');
      } else {
        alert('Erro ao atualizar alerta. Tente novamente.');
      }
    }
  };

  /**
   * Toggles the active status of a product (enabled/disabled).
   * Expects: string id - Product unique identifier, boolean currentStatus - The current active state.
   * Returns: Promise<void> - Updates the product status in local state.
   */
  const handleToggleActive = async (id: string, currentStatus: boolean | undefined) => {
    try {
      await ProductService.toggleActive(id);
      setProducts(prevProducts => prevProducts.map(productItem =>
        productItem.id === id ? { ...productItem, active: !currentStatus } : productItem
      ));
    } catch (error) {
      console.error('Error toggling product status', error);
      alert('Erro ao alterar status do produto. Tente novamente.');
    }
  };

  /**
   * Navigates to the product editing page.
   * Expects: string id - The unique identifier of the product.
   * Returns: void - Navigates user via React Router.
   */
  const handleEdit = (id: string) => {
    navigate(`/products/edit/${id}`);
  };

  /**
   * Deletes a product entirely after user confirmation.
   * Expects: string id - The unique identifier of the product.
   * Returns: Promise<void> - Reloads product list on success.
   */
  const handleDelete = async (id: string) => {
    if (!confirm('Tem certeza que deseja excluir este produto? Esta ação não pode ser desfeita.')) return;
    try {
      await ProductService.delete(id);
      await loadProducts();
    } catch (error) {
      console.error('Error deleting product', error);
      // The global overlay will handle error feedback via interceptor if needed,
      // but we keep the alert as a precaution
      alert('Erro ao excluir produto. Verifique se existem dependências.');
    }
  };

  const safeProducts = Array.isArray(products) ? products : [];

  return (
    <div className="space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-2xl font-bold text-gray-800">Produtos</h1>
          <p className="text-gray-500">Gerencie o catálogo da loja</p>
        </div>
        <div className="flex items-center gap-3">
          <div className="flex items-center border rounded-lg overflow-hidden">
            <button
              onClick={() => setDisplayMode('product')}
              className={clsx(
                "px-4 py-2 text-sm font-medium transition-all",
                displayMode === 'product' ? "bg-indigo-600 text-white" : "bg-white text-gray-600 hover:bg-gray-50"
              )}
            >
              Produtos
            </button>
            <button
              onClick={() => setDisplayMode('variant')}
              className={clsx(
                "px-4 py-2 text-sm font-medium transition-all border-l",
                displayMode === 'variant' ? "bg-indigo-600 text-white" : "bg-white text-gray-600 hover:bg-gray-50"
              )}
            >
              Variantes
            </button>
          </div>
          <button
            onClick={() => navigate('/products/new')}
            className="flex items-center gap-2 bg-indigo-600 text-white px-4 py-2 rounded-lg hover:bg-indigo-700 transition shadow-lg shadow-indigo-500/20 font-bold"
          >
            <Plus size={20} />
            Novo Produto
          </button>
        </div>
      </div>

      <div className="bg-white p-4 rounded-xl shadow-sm border border-gray-100 flex flex-col md:flex-row gap-4">
        <div className="flex-1 relative">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={20} />
          <input
            type="text"
            placeholder="Pesquisar por nome..."
            className="w-full pl-10 pr-4 py-2 border border-gray-200 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 transition-all"
            value={searchTerm}
            onChange={(event) => setSearchTerm(event.target.value)}
          />
        </div>

        <div className="flex gap-4">
          <select
            className="px-4 py-2 border border-gray-200 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 bg-white text-sm text-gray-700 font-bold"
            value={stockFilter}
            onChange={(event) => setStockFilter(event.target.value as 'all' | 'out' | 'low')}
          >
            <option value="all">📦 Todo Estoque</option>
            <option value="out">🚫 Sem Estoque</option>
            <option value="low">⚠️ Estoque Baixo (&lt;10)</option>
          </select>

          <select
            className="px-4 py-2 border border-gray-200 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 bg-white text-sm text-gray-700 font-bold"
            value={stockSort}
            onChange={(event) => setStockSort(event.target.value as 'none' | 'asc' | 'desc')}
          >
            <option value="none">⇅ Ordenação Padrão</option>
            <option value="asc">📉 Estoque: Menor primeiro</option>
            <option value="desc">📈 Estoque: Maior primeiro</option>
          </select>
        </div>
      </div>

      <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
        <div className="max-h-[calc(100vh-250px)] overflow-y-auto w-full relative" onScroll={handleScroll}>
          <table className="w-full text-left">
            <thead className="bg-gray-50 border-b sticky top-0 z-10 shadow-sm">
              <tr>
                <th className="p-4 text-sm font-semibold text-gray-600 bg-gray-50">Produto</th>
                <th className="p-4 text-sm font-semibold text-gray-600 bg-gray-50">Preço</th>
                <th className="p-4 text-sm font-semibold text-gray-600 bg-gray-50">Estoque</th>
                <th className="p-4 text-sm font-semibold text-gray-600 bg-gray-50">Status</th>
                <th className="p-4 text-sm font-semibold text-gray-600 bg-gray-50 text-right">Ações</th>
              </tr>
            </thead>
            <tbody key={displayMode} className="divide-y divide-gray-100">
              {loading && safeProducts.length === 0 ? (
                [...Array(5)].map((_, index) => (
                  <tr key={index}>
                    <td className="p-4">
                      <div className="flex items-center gap-3">
                        <Skeleton className="w-10 h-10" />
                        <div className="space-y-2">
                          <Skeleton className="h-4 w-32" variant="text" />
                          <Skeleton className="h-3 w-48" variant="text" />
                        </div>
                      </div>
                    </td>
                    <td className="p-4"><Skeleton className="h-4 w-20" variant="text" /></td>
                    <td className="p-4"><Skeleton className="h-6 w-16" variant="rect" /></td>
                    <td className="p-4"><Skeleton className="h-2 w-2 rounded-full" variant="circle" /></td>
                    <td className="p-4 text-right flex justify-end gap-2 text-gray-200">
                      <Skeleton className="h-8 w-8" variant="circle" />
                      <Skeleton className="h-8 w-8" variant="circle" />
                      <Skeleton className="h-8 w-8" variant="circle" />
                    </td>
                  </tr>
                ))
              ) : (
                <>
                  {(() => {
                    // Blindagem: Desduplicação local para evitar erros de chave/UI do backend
                    const uniqueProducts = Array.from(new Map(safeProducts.map(p => [p.id, p])).values());
                    
                    const flattened = uniqueProducts.flatMap(product => {
                      const foundMain = product.variants?.find((v: any) => v.id === product.parentVariantId || v.isMain);
                      const mainVariant = foundMain || product.variants?.[0];
                      const totalStock = (product.variants || []).reduce((acc: number, v: any) => acc + (v.stock || 0), 0);

                      if (displayMode === 'product') {
                        // Regra de Filtro de Estoque para Produtos (AGREGADO)
                        if (stockFilter === 'out' && totalStock > 0) return [];
                        if (stockFilter === 'low' && (totalStock === 0 || totalStock > 10)) return [];

                        const isOrphan = product.parentVariantId && !foundMain;
                        const productTitle = product.title || "Produto sem nome";
                        const variantTitle = mainVariant?.title;
                        const displayTitle = (isOrphan || !variantTitle || variantTitle === productTitle) 
                          ? productTitle 
                          : `${productTitle} (${variantTitle})`;

                        // Busca Global (Nome, SKU de qualquer variante)
                        if (debouncedSearch) {
                          const term = debouncedSearch.toLowerCase();
                          const matchesName = product.title?.toLowerCase().includes(term);
                          const matchesMainVariant = mainVariant?.title?.toLowerCase().includes(term);
                          const matchesSku = mainVariant?.sku?.toLowerCase().includes(term);
                          const matchesAnyVariant = product.variants?.some((v: any) => 
                            v.title?.toLowerCase().includes(term) || v.sku?.toLowerCase().includes(term)
                          );

                          if (!matchesName && !matchesMainVariant && !matchesSku && !matchesAnyVariant) return [];
                        }

                        return [{
                          ...product,
                          title: displayTitle,
                          price: mainVariant?.price || product.price || 0,
                          stock: totalStock, // Soma real calculada
                          sku: mainVariant?.sku || "",
                          description: mainVariant?.description || product.description || "Sem descrição",
                          imageUrl: mainVariant?.imageUrl || product.imageUrl || "",
                          isVariantRow: false,
                          actualId: product.id
                        }];
                      } else {
                        // Modo Variante: Mapeamento individual com herança de status e FILTRO INDIVIDUAL
                        return (product.variants || []).filter(variant => {
                          // Filtro de Estoque para Variantes (INDIVIDUAL)
                          if (stockFilter === 'out' && (variant.stock || 0) > 0) return false;
                          if (stockFilter === 'low' && ((variant.stock || 0) === 0 || (variant.stock || 0) > 10)) return false;

                          // Busca Individual
                          if (!debouncedSearch) return true;
                          const term = debouncedSearch.toLowerCase();
                          return variant.title?.toLowerCase().includes(term) || 
                                 variant.sku?.toLowerCase().includes(term) ||
                                 product.title?.toLowerCase().includes(term);
                        }).map(variant => ({
                          ...product,
                          id: `${product.id}-${variant.id}`,
                          actualId: product.id,
                          variantId: variant.id,
                          title: variant.title || "Variante sem nome",
                          price: variant.price || 0,
                          stock: variant.stock ?? 0,
                          description: variant.description || product.description || "Sem descrição",
                          sku: variant.sku,
                          imageUrl: variant.imageUrl || product.imageUrl,
                          active: product.active,
                          isVariantRow: true
                        }));
                      }
                    });

                    const result = (() => {
                      if (displayMode === 'variant' && stockSort !== 'none') {
                        return flattened.sort((a: any, b: any) => {
                          const stockA = a.stock ?? 0;
                          const stockB = b.stock ?? 0;
                          return stockSort === 'asc' ? stockA - stockB : stockB - stockA;
                        });
                      }
                      return flattened;
                    })();

                    if (result.length === 0) {
                      return (
                        <tr>
                          <td colSpan={5} className="p-8 text-center text-gray-500">
                            Nenhum produto encontrado.
                          </td>
                        </tr>
                      );
                    }

                    return result.map((item: any) => (
                    <tr key={`${item.id}-${item.isVariantRow ? 'v' : 'p'}`} className={clsx("hover:bg-gray-50 transition", item.isVariantRow && "bg-indigo-50/20")}>
                      <td className="p-4">
                        <div className="flex items-center gap-3">
                          {(() => {
                            const productItem = item.isVariantRow ? uniqueProducts.find(p => p.id === item.actualId) : item;
                            const hasIntegrityError = productItem.parentVariantId && !productItem.variants?.some((v: any) => v.id === productItem.parentVariantId);

                            // Use item data (which might be variant specific)
                            const imageUrl = item.isVariantRow ? item.imageUrl : item.variants?.find((v: any) => v.id === item.parentVariantId || v.isMain)?.imageUrl;
                            const title = item.title || "Título Indisponível";
                            const description = item.description || "Sem descrição";

                            return (
                              <>
                                <div className={clsx(
                                  "w-10 h-10 rounded-lg flex items-center justify-center overflow-hidden border flex-shrink-0 bg-white shadow-sm",
                                  hasIntegrityError ? "bg-red-50 border-red-200 text-red-500" : "border-gray-100 text-gray-400"
                                )}>
                                  {hasIntegrityError ? (
                                    <Bell size={20} />
                                  ) : imageUrl ? (
                                    <img
                                      src={getImageUrl(imageUrl)}
                                      alt={title}
                                      className="w-full h-full object-cover"
                                      onError={(event) => {
                                        (event.target as HTMLImageElement).style.display = 'none';
                                        (event.target as HTMLImageElement).parentElement!.classList.add('bg-gray-100');
                                        (event.target as HTMLImageElement).parentElement!.innerHTML = '<svg xmlns="http://www.w3.org/2000/svg" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="lucide lucide-package"><path d="m7.5 4.27 9 5.15"/><path d="M21 8a2 2 0 0 0-1-1.73l-7-4a2 2 0 0 0-2 0l-7 4A2 2 0 0 0 3 8v8a2 2 0 0 0 1 1.73l7 4a2 2 0 0 0 2 0l7-4A2 2 0 0 0 21 16Z"/><path d="m3.3 7 8.7 5 8.7-5"/><path d="M12 22v-10"/></svg>';
                                      }}
                                    />
                                  ) : (
                                    <Package size={20} />
                                  )}
                                </div>
                                <div className="overflow-hidden">
                                  <div className="flex items-center gap-2">
                                    <p
                                      className={clsx(
                                        "font-bold truncate",
                                        hasIntegrityError ? "text-red-600" : "text-gray-800"
                                      )}
                                      style={{ maxWidth: '250px' }}
                                      title={hasIntegrityError ? "Erro: Variante pai órfã" : title}
                                    >
                                      {hasIntegrityError ? `ERRO: ${title}` : title}
                                    </p>
                                    {item.sku && (
                                      <span className="text-[10px] bg-indigo-100 text-indigo-600 px-1.5 py-0.5 rounded font-black uppercase tracking-tighter">
                                        {item.sku}
                                      </span>
                                    )}
                                  </div>
                                  <p className="text-xs text-gray-500 truncate max-w-[250px]">
                                    {hasIntegrityError ? "Verifique as configurações deste produto selecionando uma nova variante pai." : description}
                                  </p>
                                </div>
                              </>
                            );
                          })()}
                        </div>
                      </td>
                      <td className="p-4 font-bold text-gray-900">
                        {item.price ? new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(item.price) : 'R$ 0,00'}
                      </td>
                      <td className="p-4">
                        {(() => {
                          if (item.stock <= 0) {
                            return (
                              <span className="px-2 py-1 rounded-full text-xs font-black bg-red-100 text-red-600 uppercase border border-red-200">
                                Sem Estoque
                              </span>
                            );
                          }

                          // Determine priority: individual for variants, most critical for products
                          let priority = null;
                          if (item.isVariantRow) {
                            priority = calculatePriority(item.stock || 0, alertSettings);
                          } else {
                            // For product rows, check if ANY variant is in a critical state
                            const variantStocks = (item.variants || []).filter((v: any) => v.active).map((v: any) => v.stock || 0);
                            const priorities = variantStocks.map(s => calculatePriority(s, alertSettings)).filter(Boolean);

                            // Most critical is the one with lowest maxLevel (e.g. red is usually lower than amber)
                            priority = priorities.sort((a, b) => a!.maxLevel - b!.maxLevel)[0] || null;
                          }

                          const preset = priority ? STOCK_COLORS[priority.color as ColorPreset] : null;

                          return (
                            <span className={clsx(
                              "px-2 py-1 rounded-full text-xs font-black transition-all",
                              preset ? clsx(preset.bg, preset.text, item.alertEnabled && "animate-pulse") : "bg-green-100 text-green-700"
                            )}>
                              {item.stock || 0} UN
                            </span>
                          );
                        })()}
                      </td>
                      <td className="p-4">
                        <span className={`inline-block w-2.5 h-2.5 rounded-full shadow-sm ${item.active ? 'bg-green-500' : 'bg-gray-300'}`} />
                      </td>
                      <td className="p-4 text-right flex justify-end gap-2">
                        <button
                          onClick={() => handleToggleActive(item.actualId || item.id, item.active)}
                          className={`transition p-1.5 rounded-md hover:bg-gray-100 ${item.active ? 'text-green-500' : 'text-gray-300'}`}
                          title={item.active ? "Desativar" : "Ativar"}
                        >
                          <Power size={18} />
                        </button>
                        <button
                          onClick={() => handleToggleAlert(item.actualId || item.id)}
                          className={`transition p-1.5 rounded-md hover:bg-gray-100 ${item.alertEnabled ? 'text-yellow-500' : 'text-gray-300'}`}
                          title="Alerta de Estoque"
                        >
                          <Bell size={18} fill={item.alertEnabled ? "currentColor" : "none"} />
                        </button>
                        <button
                          onClick={() => handleEdit(item.actualId || item.id)}
                          className="text-gray-400 hover:text-indigo-600 transition p-1.5 rounded-md hover:bg-gray-100"
                          title="Editar"
                        >
                          <Edit size={18} />
                        </button>
                        <button
                          onClick={() => handleDelete(item.actualId || item.id)}
                          className="text-gray-400 hover:text-red-600 transition p-1.5 rounded-md hover:bg-gray-100"
                          title="Excluir"
                        >
                          <Trash2 size={18} />
                        </button>
                      </td>
                      </tr>
                    ))
                  })()}
                  {isFetchingNextPage && (
                    <tr>
                      <td colSpan={5} className="p-4 text-center">
                        <div className="flex justify-center items-center gap-2">
                          <span className="w-5 h-5 border-2 border-indigo-600 border-t-transparent rounded-full animate-spin"></span>
                          <span className="text-gray-500 text-sm">Carregando mais produtos...</span>
                        </div>
                      </td>
                    </tr>
                  )}
                </>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

