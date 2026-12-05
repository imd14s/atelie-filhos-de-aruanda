import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ProductService } from '../../services/ProductService';
import type { Product, ProductVariant } from '../../types/product';
import { Package, Plus, Search, Edit, Trash2, Bell, Power } from 'lucide-react';
import { StockAlertService, type StockAlertSettings } from '../../services/StockAlertService';
import { calculatePriority, STOCK_COLORS, type ColorPreset } from '../../hooks/useStockAlerts';
import clsx from 'clsx';
import Skeleton from '../../components/ui/Skeleton';
import { getImageUrl } from '../../utils/imageUtils';
import { getVariantImages } from '../../utils/productImages';
import { ProductImageLightbox } from '../../components/common/ProductImageLightbox';
import { ProductListCard } from '../../components/products/ProductListCard';
import { useProductImageLightbox } from '../../hooks/useProductImageLightbox';
import { useIsMobileViewport } from '../../hooks/useIsMobileViewport';

interface DisplayProduct extends Product {
  displayId: string;
  displayVariant?: ProductVariant;
}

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
  const lightbox = useProductImageLightbox();
  const isMobileViewport = useIsMobileViewport();

  const [alertSettings, setAlertSettings] = useState<StockAlertSettings | null>(null);
  const navigate = useNavigate();

  /**
   * Debounces the search term by 400ms before triggering a backend fetch.
   * Prevents excessive API calls while the user is typing.
   * Expects: searchTerm string from the search input.
   * Returns: void - Sets debouncedSearch after the timeout.
   */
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

  /**
   * Triggers a backend fetch when the debounced search term changes.
   * Stock filter, sort, and display mode are handled purely client-side
   * by the displayProducts computed value, so they are NOT dependencies here.
   * Expects: debouncedSearch string.
   * Returns: void - Calls loadProducts with reset=true.
   */
  useEffect(() => {
    loadProducts(0, true);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [debouncedSearch]);

  /**
   * Fetches paginated products from the backend API.
   * Only sends search query (q) to the backend for server-side text filtering.
   * Stock filter, sort, and display mode are handled client-side in displayProducts.
   * Expects: pageNumber (page index), reset (replace or append results).
   * Returns: void - Updates products state with fetched data.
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
        q: debouncedSearch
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
   * Opens the dedicated variants screen of a product.
   * Expects: DisplayProduct - the product whose variants should be managed.
   * Returns: void - Navigates to the variants route.
   */
  const handleOpenVariants = (item: DisplayProduct) => {
    navigate(`/products/${item.productId || item.id}/variants`);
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
      // reset=true: substitui a lista (sem o produto deletado). Sem isso o
      // default reset=false faria APPEND, preservando o item excluído em prev.
      await loadProducts(0, true);
    } catch (error) {
      console.error('Error deleting product', error);
      // The global overlay will handle error feedback via interceptor if needed,
      // but we keep the alert as a precaution
      alert('Erro ao excluir produto. Verifique se existem dependências.');
    }
  };

  const safeProducts = Array.isArray(products) ? products : [];

  /**
   * Computes the list of display items based on the current mode and filters.
   * In variant mode, each product is expanded into individual variant rows.
   * In product mode, each product is shown once with its main/parent variant.
   * Client-side filters (search, stock) are applied as fallback when backend does not filter.
   * Stock ordering is applied on the loaded items (the aggregated stock column
   * cannot be safely sorted by the database).
   * Expects: safeProducts array, displayMode, debouncedSearch, stockFilter, stockSort.
   * Returns: Array of display items with displayId and displayVariant properties.
   */
  const displayProducts = (() => {
    let items: DisplayProduct[];
    if (displayMode === 'variant') {
      items = safeProducts.flatMap(product =>
        (product.variants || []).map(variant => ({
          ...product,
          displayId: `${product.id}-${variant.id}`,
          displayVariant: variant
        }))
      );
    } else {
      items = safeProducts.map(productItem => ({ ...productItem, displayId: productItem.id, displayVariant: productItem.variants?.find(variantEntry => variantEntry.id === productItem.parentVariantId || variantEntry.isMain) || productItem.variants?.[0] }));
    }

    if (debouncedSearch.trim()) {
      const query = debouncedSearch.toLowerCase();
      items = items.filter(item => {
        const variant = item.displayVariant;
        return (
          variant?.title?.toLowerCase().includes(query) ||
          variant?.sku?.toLowerCase().includes(query) ||
          variant?.description?.toLowerCase().includes(query)
        );
      });
    }

    if (stockFilter !== 'all') {
      items = items.filter(item => {
        const variant = item.displayVariant;
        const isVariantMode = displayMode === 'variant';
        const stock = isVariantMode ? (variant?.stock ?? 0) : (item.stock ?? 0);
        if (stockFilter === 'out') return stock <= 0;
        if (stockFilter === 'low') return stock > 0 && stock < 10;
        return true;
      });
    }

    // A ordenação por estoque é aplicada no cliente (o campo `stock` do produto
    // é uma fórmula agregada no banco e não pode ser usado em ORDER BY com
    // segurança). Ordenamos uma cópia para não mutar a lista original.
    if (stockSort !== 'none') {
      const sortDirection = stockSort === 'asc' ? 1 : -1;
      const resolveStock = (item: DisplayProduct): number => (
        displayMode === 'variant'
          ? (item.displayVariant?.stock ?? 0)
          : (item.stock ?? 0)
      );
      items = [...items].sort((firstItem, secondItem) => (
        (resolveStock(firstItem) - resolveStock(secondItem)) * sortDirection
      ));
    }
    return items;
  })();

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold text-gray-800">Produtos</h1>
          <p className="text-gray-500">Gerencie o catálogo da loja</p>
        </div>
        <div className="flex w-full flex-wrap items-center gap-2 sm:w-auto sm:gap-3">
          <div className="flex w-full items-center overflow-hidden rounded-lg border sm:w-auto">
            <button
              type="button"
              aria-pressed={displayMode === 'product'}
              onClick={() => setDisplayMode('product')}
              className={clsx(
                "flex-1 px-4 py-2 text-sm font-medium transition-all sm:flex-none sm:min-h-[44px]",
                displayMode === 'product' ? "bg-indigo-600 text-white" : "bg-white text-gray-600 hover:bg-gray-50"
              )}
            >
              Produtos
            </button>
            <button
              type="button"
              aria-pressed={displayMode === 'variant'}
              onClick={() => setDisplayMode('variant')}
              className={clsx(
                "flex-1 px-4 py-2 text-sm font-medium transition-all border-l sm:flex-none sm:min-h-[44px]",
                displayMode === 'variant' ? "bg-indigo-600 text-white" : "bg-white text-gray-600 hover:bg-gray-50"
              )}
            >
              Variantes
            </button>
          </div>
          <button
            onClick={() => navigate('/products/new')}
            className="flex w-full min-h-[44px] items-center justify-center gap-2 bg-indigo-600 text-white px-4 py-2 rounded-lg hover:bg-indigo-700 transition shadow-lg shadow-indigo-500/20 font-bold sm:w-auto"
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
            type="search"
            aria-label="Pesquisar produtos"
            placeholder="Pesquisar por nome..."
            className="w-full min-h-[44px] pl-10 pr-4 py-2 border border-gray-200 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 transition-all text-base sm:text-sm"
            value={searchTerm}
            onChange={(event) => setSearchTerm(event.target.value)}
          />
        </div>

        <div className="flex flex-col gap-3 sm:flex-row">
          <select
            aria-label="Filtrar por estoque"
            className="w-full min-h-[44px] px-4 py-2 border border-gray-200 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 bg-white text-base sm:text-sm text-gray-700 font-bold sm:w-auto"
            value={stockFilter}
            onChange={(event) => setStockFilter(event.target.value as 'all' | 'out' | 'low')}
          >
            <option value="all">📦 Todo Estoque</option>
            <option value="out">🚫 Sem Estoque</option>
            <option value="low">⚠️ Estoque Baixo (&lt;10)</option>
          </select>

          <select
            aria-label="Ordenar por estoque"
            className="w-full min-h-[44px] px-4 py-2 border border-gray-200 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 bg-white text-base sm:text-sm text-gray-700 font-bold sm:w-auto"
            value={stockSort}
            onChange={(event) => setStockSort(event.target.value as 'none' | 'asc' | 'desc')}
          >
            <option value="none">⇅ Ordenação Padrão</option>
            <option value="asc">📉 Estoque: Menor primeiro</option>
            <option value="desc">📈 Estoque: Maior primeiro</option>
          </select>
        </div>
      </div>

      {!isMobileViewport && (
      <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
        <div className="max-h-[calc(100dvh-250px)] overflow-x-auto overflow-y-auto w-full relative" onScroll={handleScroll}>
          <table className="w-full min-w-[720px] text-left">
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
                [...Array(5)].map((_unused, index) => (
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
                  {displayProducts.length === 0 ? (
                    <tr>
                      <td colSpan={5} className="p-8 text-center text-gray-500">
                        Nenhum produto encontrado.
                      </td>
                    </tr>
                  ) : (
    displayProducts.map((item: DisplayProduct) => {
      const variant = item.displayVariant;
      const isVariantMode = displayMode === 'variant';
      const mainVariant = item.variants?.find(variantEntry => variantEntry.id === item.parentVariantId || variantEntry.isMain) || item.variants?.[0];
      const isMainVariant = variant?.id === mainVariant?.id;
      const hasIntegrityError = displayMode === 'product' && item.parentVariantId && !item.variants?.some(variantEntry => variantEntry.id === item.parentVariantId);

                      const imageUrl = variant?.imageUrl;
                      const title = variant?.title || "Título Indisponível";
                      const rawDescription = variant?.description || "Sem descrição";
                      // A descrição é salva como HTML rico (ex.: "<p>Texto</p>"). Na
                      // listagem queremos um preview de texto puro, então removemos
                      // as tags. O HTML é preservado intacto no detalhe do produto.
                      const description = rawDescription.replace(/<[^>]*>/g, '').trim() || "Sem descrição";
              const productSku = variant?.sku;
              const color = variant?.color;
              const size = variant?.size;
              const price = variant?.price;

                      return (
                        <tr key={item.displayId} onClick={() => { if (!hasIntegrityError) { handleOpenVariants(item); } }} className={clsx("hover:bg-gray-50 transition cursor-pointer", isVariantMode && !isMainVariant && "bg-indigo-50/20")}>
                          <td className="p-4">
                            <div className="flex items-center gap-3">
                              <div className={clsx(
                                "w-10 h-10 rounded-lg flex items-center justify-center overflow-hidden border flex-shrink-0 bg-white shadow-sm",
                                hasIntegrityError ? "bg-red-50 border-red-200 text-red-500" : "border-gray-100 text-gray-400"
                              )}>
                                {hasIntegrityError ? (
                                  <Bell size={20} />
                                ) : imageUrl ? (
                                  <button
                                    type="button"
                                    onClick={(event) => {
                                      event.stopPropagation();
                                      const images = getVariantImages(variant, item);
                                      lightbox.open(images, title, Math.max(images.indexOf(imageUrl), 0));
                                    }}
                                    aria-label="Visualizar imagem do produto"
                                    className="block w-full h-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500"
                                  >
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
                                  </button>
                                ) : (
                                  <Package size={20} />
                                )}
                              </div>
                              <div className="overflow-hidden">
                                <div className="flex items-center gap-2">
        <p
          data-testid="product-title"
          className={clsx(
            "font-bold truncate max-w-[250px]",
            hasIntegrityError ? "text-red-600" : "text-gray-800"
          )}
          title={hasIntegrityError ? "Erro: Variante pai órfã" : title}
        >
          {hasIntegrityError ? `ERRO: ${title}` : title}
        </p>
{productSku && (
      <span data-testid="product-sku" className="text-[10px] bg-indigo-100 text-indigo-600 px-1.5 py-0.5 rounded font-black uppercase tracking-tighter">
        {productSku}
                      </span>
                    )}
                    {color && (
                      <span className="text-[10px] bg-purple-100 text-purple-600 px-1.5 py-0.5 rounded font-medium flex items-center gap-1">
                        <span className="w-2 h-2 rounded-full bg-purple-400" />
                        {color}
                      </span>
                    )}
                    {size && (
                      <span className="text-[10px] bg-amber-100 text-amber-600 px-1.5 py-0.5 rounded font-medium">
                        {size}
                      </span>
                    )}
                                </div>
                                <p className="text-xs text-gray-500 truncate max-w-[250px]">
                                  {hasIntegrityError ? "Verifique as configurações deste produto selecionando uma nova variante pai." : description}
                                </p>
                              </div>
                            </div>
                          </td>
                          <td className="p-4 font-bold text-gray-900">
                            {price ? new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(price) : 'R$ 0,00'}
                          </td>
        <td className="p-4" data-testid="product-stock">
          {(() => {
            const stock = isVariantMode
              ? (variant?.stock ?? 0)
              : (item.stock ?? 0);
            if (stock <= 0) {
              return (
                <span className="px-2 py-1 rounded-full text-xs font-black bg-red-100 text-red-600 uppercase border border-red-200">
                  Sem Estoque
                </span>
              );
            }

                              const priority = calculatePriority(stock, alertSettings);
                              const preset = priority ? STOCK_COLORS[priority.color as ColorPreset] : null;

                              return (
                                <span className={clsx(
                                  "px-2 py-1 rounded-full text-xs font-black transition-all",
                                  preset ? clsx(preset.bg, preset.text, item.alertEnabled && "animate-pulse") : "bg-green-100 text-green-700"
                                )}>
                                  {stock} UN
                                </span>
                              );
                            })()}
                          </td>
                          <td className="p-4">
                            <span className={`inline-block w-2.5 h-2.5 rounded-full shadow-sm ${(variant?.active ?? item.active) ? 'bg-green-500' : 'bg-gray-300'}`} />
                          </td>
                          <td className="p-4 text-right flex justify-end gap-2">
                            {displayMode === 'product' ? (
                              <>
                                <button
                                  onClick={(event) => { event.stopPropagation(); handleToggleActive(item.productId || item.id, item.active); }}
                                  className={`transition p-1.5 rounded-md hover:bg-gray-100 ${item.active ? 'text-green-500' : 'text-gray-300'}`}
                                  title={item.active ? "Desativar" : "Ativar"}
                                >
                                  <Power size={18} />
                                </button>
                                <button
                                  onClick={(event) => { event.stopPropagation(); handleToggleAlert(item.productId || item.id); }}
                                  className={`transition p-1.5 rounded-md hover:bg-gray-100 ${item.alertEnabled ? 'text-yellow-500' : 'text-gray-300'}`}
                                  title="Alerta de Estoque"
                                >
                                  <Bell size={18} fill={item.alertEnabled ? "currentColor" : "none"} />
                                </button>
                                <button
                                  onClick={(event) => { event.stopPropagation(); handleEdit(item.productId || item.id); }}
                                  className="text-gray-400 hover:text-indigo-600 transition p-1.5 rounded-md hover:bg-gray-100"
                                  title="Editar"
                                >
                                  <Edit size={18} />
                                </button>
                                <button
                                  onClick={(event) => { event.stopPropagation(); handleDelete(item.productId || item.id); }}
                                  className="text-gray-400 hover:text-red-600 transition p-1.5 rounded-md hover:bg-gray-100"
                                  title="Excluir"
                                >
                                  <Trash2 size={18} />
                                </button>
                              </>
                            ) : (
                              <button
                                onClick={(event) => { event.stopPropagation(); handleEdit(item.productId || item.id); }}
                                className="text-gray-400 hover:text-indigo-600 transition p-1.5 rounded-md hover:bg-gray-100"
                                title="Editar"
                              >
                                <Edit size={18} />
                              </button>
                            )}
                          </td>
                        </tr>
                      );
                    })
                  )}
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
      )}

      {isMobileViewport && (
        <div className="space-y-4">
          {loading && safeProducts.length === 0 ? (
            [...Array(4)].map((_unused, index) => (
              <div key={index} className="h-40 animate-pulse rounded-xl bg-gray-100" />
            ))
          ) : displayProducts.length === 0 ? (
            <div className="rounded-xl border border-gray-100 bg-white p-8 text-center text-gray-500">
              Nenhum produto encontrado.
            </div>
          ) : (
            displayProducts.map((item: DisplayProduct) => {
              const variant = item.displayVariant;
              const isVariantMode = displayMode === 'variant';
              const hasIntegrityError = displayMode === 'product' && item.parentVariantId && !item.variants?.some(variantEntry => variantEntry.id === item.parentVariantId);
              const rawDescription = variant?.description || 'Sem descrição';
              const description = rawDescription.replace(/<[^>]*>/g, '').trim() || 'Sem descrição';
              const stock = isVariantMode ? (variant?.stock ?? 0) : (item.stock ?? 0);

              return (
                <ProductListCard
                  key={item.displayId}
                  title={variant?.title || 'Título Indisponível'}
                  sku={variant?.sku}
                  description={hasIntegrityError
                    ? 'Verifique as configurações deste produto selecionando uma nova variante pai.'
                    : description}
                  imageUrl={variant?.imageUrl}
                  price={variant?.price}
                  stock={stock}
                  isActive={variant?.active ?? item.active ?? true}
                  hasIntegrityError={Boolean(hasIntegrityError)}
                  variantCount={item.variants?.length ?? 0}
                  onOpen={() => {
                    if (hasIntegrityError) {
                      handleEdit(item.productId || item.id);
                    } else {
                      handleOpenVariants(item);
                    }
                  }}
                  onEdit={() => handleEdit(item.productId || item.id)}
                />
              );
            })
          )}
          {isFetchingNextPage && (
            <div className="flex items-center justify-center gap-2 py-4">
              <span className="h-5 w-5 animate-spin rounded-full border-2 border-indigo-600 border-t-transparent" />
              <span className="text-sm text-gray-500">Carregando mais produtos...</span>
            </div>
          )}
          {!loading && !isFetchingNextPage && hasMore && (
            <button
              type="button"
              onClick={() => loadProducts(page + 1, false)}
              className="flex min-h-[44px] w-full items-center justify-center rounded-xl border border-gray-200 bg-white px-4 py-2 text-sm font-bold text-indigo-600 transition-colors hover:bg-gray-50 active:bg-gray-100"
            >
              Carregar mais produtos
            </button>
          )}
        </div>
      )}

    <ProductImageLightbox
      isOpen={lightbox.isOpen}
      images={lightbox.images}
      initialIndex={lightbox.initialIndex}
      title={lightbox.title}
      onClose={lightbox.close}
    />
    </div>
  );
}

