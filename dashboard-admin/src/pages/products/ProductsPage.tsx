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
  }, [debouncedSearch, stockFilter]);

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
        stockFilter: stockFilter !== 'all' ? stockFilter : undefined
      });

      setProducts(prev => reset ? data.content : [...prev, ...data.content]);
      setHasMore(pageNumber + 1 < data.totalPages);
      setPage(pageNumber);
    } catch (error) {
      console.error('Erro ao carregar produtos', error);
      if (reset) setProducts([]);
    } finally {
      setLoading(false);
      setIsFetchingNextPage(false);
    }
  };

  /**
   * Handler for infinite scroll intersection
   */
  const handleScroll = (e: React.UIEvent<HTMLDivElement>) => {
    const { scrollTop, clientHeight, scrollHeight } = e.currentTarget;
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
      // Agora esperamos a API confirmar antes de atualizar o estado local
      await ProductService.toggleAlert(id);

      setProducts(prevProducts => prevProducts.map(productItem =>
        productItem.id === id ? { ...productItem, alertEnabled: !productItem.alertEnabled } : productItem
      ));
    } catch (error: unknown) {
      console.error('Erro ao atualizar alerta', error);
      const err = error as { response?: { status?: number } };
      if (err.response?.status === 404) {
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
      console.error('Erro ao alternar status do produto', error);
      alert('Erro ao alterar o status do produto. Tente novamente.');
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
      console.error('Erro ao excluir produto', error);
      // O overlay global cuidará do feedback de erro via interceptor se necessário, 
      // mas mantemos o alert por precaução
      alert('Erro ao excluir produto. Verifique se não há dependências.');
    }
  };

  // Garante que products é um array antes de filtrar
  const safeProducts = Array.isArray(products) ? products : [];

  const sortedProducts = [...safeProducts].sort((productA, productB) => {
      if (stockSort === 'asc') return (productA.stock || 0) - (productB.stock || 0);
      if (stockSort === 'desc') return (productB.stock || 0) - (productA.stock || 0);
      return 0;
    });

  return (
    <div className="space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-2xl font-bold text-gray-800">Produtos</h1>
          <p className="text-gray-500">Gerencie o catálogo da loja</p>
        </div>
        <button
          onClick={() => navigate('/products/new')}
          className="flex items-center gap-2 bg-indigo-600 text-white px-4 py-2 rounded-lg hover:bg-indigo-700 transition"
        >
          <Plus size={20} />
          Novo Produto
        </button>
      </div>

      <div className="bg-white p-4 rounded-xl shadow-sm border border-gray-100 flex flex-col md:flex-row gap-4">
        <div className="flex-1 relative">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={20} />
          <input
            type="text"
            placeholder="Buscar por nome..."
            className="w-full pl-10 pr-4 py-2 border rounded-lg outline-none focus:ring-2 focus:ring-indigo-500"
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
          />
        </div>

        <div className="flex gap-4">
          <select
            className="px-4 py-2 border rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 bg-white text-sm text-gray-700 font-medium"
            value={stockFilter}
            onChange={(e) => setStockFilter(e.target.value as 'all' | 'out' | 'low')}
          >
            <option value="all">📦 Todos os Estoques</option>
            <option value="out">🚫 Sem Estoque</option>
            <option value="low">⚠️ Estoque Baixo (&lt;10)</option>
          </select>

          <select
            className="px-4 py-2 border rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 bg-white text-sm text-gray-700 font-medium"
            value={stockSort}
            onChange={(e) => setStockSort(e.target.value as 'none' | 'asc' | 'desc')}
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
          <tbody className="divide-y divide-gray-100">
            {loading ? (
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
            ) : sortedProducts.length === 0 ? (
              <tr>
                <td colSpan={5} className="p-8 text-center text-gray-500">
                  Nenhum produto encontrado.
                </td>
              </tr>
            ) : (
              <>
                {sortedProducts.map((product) => (
                  <tr key={product.id} className="hover:bg-gray-50 transition">
                  <td className="p-4">
                    <div className="flex items-center gap-3">
                      {(() => {
                        const hasIntegrityError = product.parentVariantId && !product.variants?.some(variant => variant.id === product.parentVariantId);
                        
                        // Agora usamos os campos agregados preenchidos pelo ProductService
                        const mainVariant = product.variants?.find(variant => variant.id === product.parentVariantId || variant.isMain);
                        const imageUrl = mainVariant?.imageUrl;
                        const title = mainVariant?.title || product.title || "Título Indisponível";
                        const description = mainVariant?.description || product.description || "Sem descrição";

                        return (
                          <>
                            <div className={clsx(
                              "w-10 h-10 rounded-lg flex items-center justify-center overflow-hidden border flex-shrink-0",
                              hasIntegrityError ? "bg-red-50 border-red-200 text-red-500" : "bg-gray-100 border-gray-100 text-gray-400"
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
                              <p
                                className={clsx(
                                  "font-medium truncate",
                                  hasIntegrityError ? "text-red-600" : "text-gray-800"
                                )}
                                style={{ maxWidth: '250px' }}
                                title={hasIntegrityError ? "Erro: Variante Pai Órfã" : title}
                              >
                                {hasIntegrityError ? `ERRO: ${title}` : title}
                              </p>
                              <p className="text-xs text-gray-500 truncate max-w-[250px]">
                                {hasIntegrityError ? "Verifique as configurações deste produto selecionando uma nova variante pai." : description}
                              </p>
                            </div>
                          </>
                        );
                      })()}
                    </div>
                  </td>
                  <td className="p-4 font-medium text-gray-700">
                    {product.price ? new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(product.price) : 'R$ 0,00'}
                  </td>
                  <td className="p-4">
                    {product.stock <= 0 ? (
                      <span className="px-2 py-1 rounded-full text-xs font-bold bg-gray-100 text-gray-400 uppercase border border-gray-200">
                        Sem Estoque
                      </span>
                    ) : (() => {
                      const priority = calculatePriority(product.stock || 0, alertSettings);
                      const preset = priority ? STOCK_COLORS[priority.color as ColorPreset] : null;

                      return (
                        <span className={clsx(
                          "px-2 py-1 rounded-full text-xs font-bold transition-all",
                          preset ? clsx(preset.bg, preset.text, product.alertEnabled && "animate-pulse") : "bg-green-100 text-green-700"
                        )}>
                          {product.stock || 0} un
                        </span>
                      );
                    })()}
                  </td>
                  <td className="p-4">
                    <span className={`inline-block w-2 h-2 rounded-full ${product.active ? 'bg-green-500' : 'bg-gray-300'}`} />
                  </td>
                  <td className="p-4 text-right flex justify-end gap-2">
                    <button
                      onClick={() => handleToggleActive(product.id, product.active)}
                      className={`transition ${product.active ? 'text-green-500 hover:text-green-600' : 'text-gray-300 hover:text-gray-500'}`}
                      title={product.active ? "Desativar Produto" : "Ativar Produto"}
                    >
                      <Power size={18} />
                    </button>
                    <button
                      onClick={() => handleToggleAlert(product.id)}
                      className={`transition ${product.alertEnabled ? 'text-yellow-500 hover:text-yellow-600' : 'text-gray-300 hover:text-gray-500'}`}
                      title={product.alertEnabled ? "Alerta de Estoque Ativo" : "Ativar Alerta de Estoque"}
                    >
                      <Bell size={18} fill={product.alertEnabled ? "currentColor" : "none"} />
                    </button>
                    <button
                      onClick={() => handleEdit(product.id)}
                      className="text-gray-400 hover:text-indigo-600 transition"
                      title="Editar Produto"
                    >
                      <Edit size={18} />
                    </button>
                    <button
                      onClick={() => handleDelete(product.id)}
                      className="text-gray-400 hover:text-red-600 transition"
                      title="Excluir Produto"
                    >
                      <Trash2 size={18} />
                    </button>
                  </td>
                </tr>
              ))}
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

