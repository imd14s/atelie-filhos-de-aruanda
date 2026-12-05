import { useCallback, useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Crown, Edit3, Package, Plus, SlidersHorizontal, Trash2 } from 'lucide-react';
import { ProductService } from '../../services/ProductService';
import type { Product, ProductVariant } from '../../types/product';
import { getImageUrl } from '../../utils/imageUtils';
import { getVariantImages } from '../../utils/productImages';
import { ProductImageLightbox } from '../../components/common/ProductImageLightbox';
import { useProductImageLightbox } from '../../hooks/useProductImageLightbox';
import { VariantCard } from '../../components/products/VariantCard';
import { VariantQuickEditSheet } from '../../components/products/VariantQuickEditSheet';
import { useToast } from '../../context/ToastContext';
import { useIsMobileViewport } from '../../hooks/useIsMobileViewport';
import { formatCurrency } from '../../utils/currency';

/**
 * Página dedicada de gestão das variantes de um produto.
 *
 * Substitui o modal com tabela horizontal: no celular as variantes viram
 * cartões e a edição acontece em tela cheia, sem rolagem lateral.
 *
 * @returns tela com a lista de variantes do produto
 */
export function ProductVariantsPage() {
  const { productId } = useParams<{ productId: string }>();
  const navigate = useNavigate();
  const { addToast } = useToast();
  const lightbox = useProductImageLightbox();
  const isMobileViewport = useIsMobileViewport();

  const [product, setProduct] = useState<Product | null>(null);
  const [variants, setVariants] = useState<ProductVariant[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [busyVariantId, setBusyVariantId] = useState<string | null>(null);
  const [quickEditVariant, setQuickEditVariant] = useState<ProductVariant | null>(null);
  const [isSavingQuickEdit, setIsSavingQuickEdit] = useState(false);

  /**
   * Carrega o produto e suas variantes.
   */
  const loadProduct = useCallback(async () => {
    if (!productId) return;
    setLoading(true);
    setLoadError(null);
    try {
      const loadedProduct = await ProductService.getById(productId);
      setProduct(loadedProduct);
      setVariants(loadedProduct.variants ?? []);
    } catch (error) {
      console.error('Erro ao carregar variantes do produto:', error);
      setLoadError('Não foi possível carregar as variantes deste produto.');
    } finally {
      setLoading(false);
    }
  }, [productId]);

  useEffect(() => {
    loadProduct();
  }, [loadProduct]);

  /**
   * Atualiza uma variante na lista local após uma alteração salva.
   *
   * @param variant variante atualizada
   */
  const applyVariantUpdate = (variant: ProductVariant) => {
    const updatedVariants = variants.map((item) => (item.id === variant.id ? { ...item, ...variant } : item));
    setVariants(updatedVariants);
    setProduct((current) => (current ? { ...current, variants: updatedVariants } : current));
  };

  /**
   * Define a variante como principal do produto.
   *
   * @param variant variante que deve virar a principal
   */
  const handleMakeMain = async (variant: ProductVariant) => {
    if (!productId || !variant.id) return;
    setBusyVariantId(variant.id);
    try {
      await ProductService.patchVariant(productId, variant.id, { isMain: true });
      setVariants((current) =>
        current.map((item) => ({
          ...item,
          isMain: item.id === variant.id
        }))
      );
      addToast('Variante principal atualizada.', 'success');
    } catch (error) {
      console.error('Erro ao definir variante principal:', error);
      addToast('Não foi possível alterar a variante principal.', 'error');
    } finally {
      setBusyVariantId(null);
    }
  };

  /**
   * Exclui uma variante do produto.
   *
   * @param variant variante que será removida
   */
  const handleDelete = async (variant: ProductVariant) => {
    if (!productId || !variant.id) return;
    if (variants.length <= 1) {
      addToast('O produto precisa ter pelo menos uma variante.', 'error');
      return;
    }
    if (!window.confirm(`Excluir a variante "${variant.title}"?`)) return;

    setBusyVariantId(variant.id);
    try {
      await ProductService.deleteVariant(productId, variant.id);
      setVariants((current) => current.filter((item) => item.id !== variant.id));
      addToast('Variante excluída com sucesso.', 'success');
    } catch (error) {
      console.error('Erro ao excluir variante:', error);
      addToast('Não foi possível excluir a variante.', 'error');
    } finally {
      setBusyVariantId(null);
    }
  };

  /**
   * Salva o ajuste rápido de estoque e preço.
   *
   * @param values novos valores de estoque e preço
   */
  const handleQuickSave = async (values: { stock: number; price: number; originalPrice: number }) => {
    if (!productId || !quickEditVariant?.id) return;
    setIsSavingQuickEdit(true);
    try {
      await ProductService.patchVariant(productId, quickEditVariant.id, {
        stock: values.stock,
        price: values.price,
        originalPrice: values.originalPrice
      });
      applyVariantUpdate({
        ...quickEditVariant,
        stock: values.stock,
        price: values.price,
        originalPrice: values.originalPrice
      });
      setQuickEditVariant(null);
      addToast('Ajuste salvo com sucesso.', 'success');
    } catch (error) {
      console.error('Erro ao salvar ajuste rápido:', error);
      addToast('Não foi possível salvar o ajuste.', 'error');
    } finally {
      setIsSavingQuickEdit(false);
    }
  };

  /**
   * Abre a tela de edição de uma variante.
   *
   * @param variant variante a editar
   */
  const handleEdit = (variant: ProductVariant) => {
    navigate(`/products/${productId}/variants/${variant.id}`);
  };

  const totalStock = variants.reduce((accumulator, variant) => accumulator + (variant.stock ?? 0), 0);
  const activeVariants = variants.filter((variant) => variant.active !== false).length;
  const mainVariant = variants.find((variant) => variant.isMain) ?? variants[0];
  const lowestPrice = variants.length > 0 ? Math.min(...variants.map((variant) => variant.price ?? 0)) : 0;
  const highestPrice = variants.length > 0 ? Math.max(...variants.map((variant) => variant.price ?? 0)) : 0;

  if (loading) {
    return (
      <div className="space-y-4">
        <div className="h-8 w-40 animate-pulse rounded bg-gray-200" />
        <div className="h-24 animate-pulse rounded-xl bg-gray-100" />
        <div className="h-40 animate-pulse rounded-xl bg-gray-100" />
      </div>
    );
  }

  if (loadError) {
    return (
      <div className="space-y-4">
        <button
          type="button"
          onClick={() => navigate('/products')}
          className="inline-flex min-h-[44px] items-center gap-2 rounded-lg px-2 text-sm font-bold text-indigo-600"
        >
          <ArrowLeft size={18} />
          Voltar para produtos
        </button>
        <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-4 text-sm font-semibold text-red-700">
          {loadError}
          <button
            type="button"
            onClick={loadProduct}
            className="mt-3 block min-h-[44px] w-full rounded-lg bg-red-600 px-4 py-2 font-bold text-white"
          >
            Tentar novamente
          </button>
        </div>
      </div>
    );
  }

  return (
    <div className="space-y-5 pb-8">
      <button
        type="button"
        onClick={() => navigate('/products')}
        className="inline-flex min-h-[44px] items-center gap-2 rounded-lg px-2 text-sm font-bold text-indigo-600 transition-colors hover:bg-indigo-50"
      >
        <ArrowLeft size={18} />
        Voltar para produtos
      </button>

      <header className="rounded-xl border border-gray-100 bg-white p-4 shadow-sm">
        <div className="flex items-start gap-3">
          <div className="flex h-16 w-16 shrink-0 items-center justify-center overflow-hidden rounded-lg border border-gray-100 bg-gray-50 text-gray-400">
            <Package size={24} />
          </div>
          <div className="min-w-0 flex-1">
            <h1 className="text-xl font-bold text-gray-800">Variantes do produto</h1>
            <p className="truncate text-sm text-gray-500">
              {mainVariant?.sku ? `SKU principal: ${mainVariant.sku}` : 'Gerencie preço, estoque e variantes'}
            </p>
          </div>
        </div>

        <dl className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-4">
          <div className="rounded-lg bg-gray-50 p-3">
            <dt className="text-[10px] font-bold uppercase tracking-wider text-gray-400">Variantes</dt>
            <dd className="text-base font-bold text-gray-800">{variants.length}</dd>
          </div>
          <div className="rounded-lg bg-gray-50 p-3">
            <dt className="text-[10px] font-bold uppercase tracking-wider text-gray-400">Ativas</dt>
            <dd className="text-base font-bold text-gray-800">{activeVariants}</dd>
          </div>
          <div className="rounded-lg bg-gray-50 p-3">
            <dt className="text-[10px] font-bold uppercase tracking-wider text-gray-400">Estoque total</dt>
            <dd className="text-base font-bold text-gray-800">{totalStock}</dd>
          </div>
          <div className="rounded-lg bg-gray-50 p-3">
            <dt className="text-[10px] font-bold uppercase tracking-wider text-gray-400">Faixa de preço</dt>
            <dd className="text-base font-bold text-gray-800">
              {variants.length === 1
                ? formatCurrency(lowestPrice)
                : `${formatCurrency(lowestPrice)} - ${formatCurrency(highestPrice)}`}
            </dd>
          </div>
        </dl>

        <button
          type="button"
          onClick={() => navigate(`/products/${productId}/variants/new`)}
          className="mt-4 flex min-h-[48px] w-full items-center justify-center gap-2 rounded-lg bg-indigo-600 px-4 py-3 text-base font-bold text-white transition-colors hover:bg-indigo-700 active:bg-indigo-800 sm:w-auto"
        >
          <Plus size={18} />
          Adicionar variante
        </button>
      </header>

      {variants.length === 0 ? (
        <div className="rounded-xl border border-dashed border-gray-200 bg-white p-8 text-center">
          <p className="text-base font-bold text-gray-700">Este produto ainda não tem variantes</p>
          <p className="mt-1 text-sm text-gray-500">Crie a primeira variante para começar a vender.</p>
          <button
            type="button"
            onClick={() => navigate(`/products/${productId}/variants/new`)}
            className="mt-4 inline-flex min-h-[48px] items-center justify-center gap-2 rounded-lg bg-indigo-600 px-5 py-3 text-base font-bold text-white"
          >
            <Plus size={18} />
            Adicionar variante
          </button>
        </div>
      ) : (
        <>
          {/* Mobile - cartões */}
          {isMobileViewport && (
            <div className="space-y-3">
              {variants.map((variant) => (
                <VariantCard
                  key={variant.id}
                  variant={variant}
                  onEdit={handleEdit}
                  onQuickEdit={setQuickEditVariant}
                  onMakeMain={handleMakeMain}
                  onDelete={handleDelete}
                  isMakingMain={busyVariantId === variant.id}
                  isDeleting={busyVariantId === variant.id}
                />
              ))}
            </div>
          )}

          {/* Desktop - tabela compacta */}
          {!isMobileViewport && (
            <div className="overflow-x-auto rounded-xl border border-gray-100 bg-white shadow-sm">
            <table className="w-full min-w-[720px] text-left">
              <thead className="border-b border-gray-100 bg-gray-50">
                <tr>
                  <th className="p-3 text-xs font-bold uppercase text-gray-500">Produto</th>
                  <th className="p-3 text-xs font-bold uppercase text-gray-500">Atributos</th>
                  <th className="p-3 text-xs font-bold uppercase text-gray-500">Preço</th>
                  <th className="p-3 text-xs font-bold uppercase text-gray-500">Estoque</th>
                  <th className="p-3 text-right text-xs font-bold uppercase text-gray-500">Ações</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {variants.map((variant) => {
                  const variantImage = variant.imageUrl ? getImageUrl(variant.imageUrl) : '';
                  return (
                    <tr key={variant.id} className="transition-colors hover:bg-gray-50">
                      <td className="p-3">
                        <div className="flex items-center gap-3">
                          <div className="flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-lg border border-gray-100 bg-gray-50 text-gray-400">
                            {variantImage ? (
                              <button
                                type="button"
                                onClick={() => {
                                  const images = getVariantImages(variant, product ?? undefined);
                                  lightbox.open(images, variant.title, Math.max(images.indexOf(variantImage), 0));
                                }}
                                aria-label="Visualizar imagem da variante"
                                className="h-full w-full focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500"
                              >
                                <img
                                  src={variantImage}
                                  alt={`Foto da variante ${variant.title}`}
                                  width={40}
                                  height={40}
                                  loading="lazy"
                                  decoding="async"
                                  className="h-full w-full object-cover"
                                />
                              </button>
                            ) : (
                              <Package size={18} />
                            )}
                          </div>
                          <div className="min-w-0">
                            <p className="truncate text-sm font-bold text-gray-800">{variant.title}</p>
                            <p className="text-xs text-gray-500">{variant.sku ? `SKU ${variant.sku}` : 'Sem SKU'}</p>
                          </div>
                        </div>
                      </td>
                      <td className="p-3 text-xs text-gray-600">
                        <div className="flex flex-wrap gap-1">
                          {variant.isMain && (
                            <span className="rounded-full bg-amber-50 px-2 py-0.5 font-bold text-amber-700">Principal</span>
                          )}
                          {variant.color && (
                            <span className="rounded-full bg-purple-50 px-2 py-0.5 font-semibold text-purple-700">
                              {variant.color}
                            </span>
                          )}
                          {variant.size && (
                            <span className="rounded-full bg-gray-100 px-2 py-0.5 font-semibold text-gray-700">
                              {variant.size}
                            </span>
                          )}
                          {variant.active === false && (
                            <span className="rounded-full bg-gray-100 px-2 py-0.5 font-semibold text-gray-600">
                              Inativa
                            </span>
                          )}
                        </div>
                      </td>
                      <td className="p-3">
                        <span className="text-sm font-bold text-gray-900">{formatCurrency(variant.price)}</span>
                        {(variant.originalPrice ?? 0) > (variant.price ?? 0) && (
                          <span className="ml-2 text-xs text-gray-400 line-through">{formatCurrency(variant.originalPrice)}</span>
                        )}
                      </td>
                      <td className="p-3">
                        <span
                          className={`rounded-full px-2 py-1 text-xs font-bold uppercase ${
                            (variant.stock ?? 0) <= 0
                              ? 'bg-red-50 text-red-700'
                              : (variant.stock ?? 0) < 10
                                ? 'bg-amber-50 text-amber-700'
                                : 'bg-emerald-50 text-emerald-700'
                          }`}
                        >
                          {variant.stock ?? 0} un
                        </span>
                      </td>
                      <td className="p-3">
                        <div className="flex items-center justify-end gap-1">
                          <button
                            type="button"
                            onClick={() => handleEdit(variant)}
                            aria-label={`Editar ${variant.title}`}
                            title="Editar"
                            className="flex h-11 w-11 items-center justify-center rounded-lg text-gray-500 transition-colors hover:bg-indigo-50 hover:text-indigo-600"
                          >
                            <Edit3 size={18} />
                          </button>
                          <button
                            type="button"
                            onClick={() => setQuickEditVariant(variant)}
                            aria-label={`Ajustar ${variant.title}`}
                            title="Ajustar estoque e preço"
                            className="flex h-11 w-11 items-center justify-center rounded-lg text-gray-500 transition-colors hover:bg-gray-100 hover:text-gray-700"
                          >
                            <SlidersHorizontal size={18} />
                          </button>
                          <button
                            type="button"
                            onClick={() => handleMakeMain(variant)}
                            disabled={variant.isMain || busyVariantId === variant.id}
                            aria-label={`Tornar ${variant.title} principal`}
                            title="Tornar principal"
                            className="flex h-11 w-11 items-center justify-center rounded-lg text-gray-500 transition-colors hover:bg-amber-50 hover:text-amber-600 disabled:opacity-40"
                          >
                            <Crown size={18} />
                          </button>
                          <button
                            type="button"
                            onClick={() => handleDelete(variant)}
                            disabled={busyVariantId === variant.id}
                            aria-label={`Excluir ${variant.title}`}
                            title="Excluir"
                            className="flex h-11 w-11 items-center justify-center rounded-lg text-gray-500 transition-colors hover:bg-red-50 hover:text-red-600 disabled:opacity-40"
                          >
                            <Trash2 size={18} />
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
              </table>
            </div>
          )}
        </>
      )}

      {quickEditVariant && (
        <VariantQuickEditSheet
          key={quickEditVariant.id}
          variant={quickEditVariant}
          onClose={() => setQuickEditVariant(null)}
          onSave={handleQuickSave}
          isSaving={isSavingQuickEdit}
        />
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
