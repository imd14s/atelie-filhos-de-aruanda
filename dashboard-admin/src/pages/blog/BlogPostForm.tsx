import React, { useState, useEffect } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Save, X, Eye, Upload, Loader2, Trash2, GripVertical, ArrowUp, ArrowDown, Search } from 'lucide-react';
import type { BlogPostRequest, BlogCategory } from '../../services/api/blog.service';
import { BlogService } from '../../services/api/blog.service';
import { MediaService } from '../../services/MediaService';
import { ProductService, type Product } from '../../services/ProductService';
import { getImageUrl } from '../../utils/imageUtils';
import { useToast } from '../../context/ToastContext';
import { RichTextEditor } from '../../components/common/RichTextEditor';
import { CreatableBlogCategorySelect } from '../../components/blog/CreatableBlogCategorySelect';
import { normalizeYoutubeUrl } from '../../utils/videoUtils';

/**
 * Utilitário para converter links do YouTube no conteúdo em iframes para o Preview.
 * Mantém a ordem exata em que foram inseridos no editor.
 */
const parseVideoContent = (html: string): string => {
  if (!html) return html;
  const tempDiv = document.createElement('div');
  tempDiv.innerHTML = html;
  
  const links = tempDiv.querySelectorAll('a');
  links.forEach(link => {
    const href = link.getAttribute('href') || '';
    if (href.includes('youtube.com') || href.includes('youtu.be')) {
      const embedUrl = normalizeYoutubeUrl(href);
      const iframe = document.createElement('iframe');
      iframe.setAttribute('src', embedUrl);
      iframe.setAttribute('frameborder', '0');
      iframe.setAttribute('allowfullscreen', 'true');
      iframe.setAttribute('class', 'ql-video');
      iframe.setAttribute('style', 'aspect-ratio: 16/9; width: 100%; border-radius: 12px; margin: 1.5rem 0; box-shadow: 0 4px 12px rgba(0,0,0,0.05);');
      iframe.setAttribute('allow', 'accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share');
      
      link.parentNode?.replaceChild(iframe, link);
    }
  });

  return tempDiv.innerHTML;
};

export function BlogPostForm() {
  const { id } = useParams<{ id: string }>();
  const isEditing = !!id;
  const navigate = useNavigate();
  const { addToast } = useToast();

  const [categories, setCategories] = useState<BlogCategory[]>([]);
  const [formData, setFormData] = useState<BlogPostRequest>({
    title: '',
    content: '',
    coverImageUrl: '',
    videoUrl: '',
    categoryId: '',
    active: true,
  });
  const [loading, setLoading] = useState(false);
  const [initialLoading, setInitialLoading] = useState(true);
  const [previewOpen, setPreviewOpen] = useState(false);
  const [newCategoryName, setNewCategoryName] = useState<string | null>(null);
  const [categoryError, setCategoryError] = useState('');
  const [titleError, setTitleError] = useState('');
  const [coverError, setCoverError] = useState('');
  
  // Product Selector State (Coupon Pattern)
  const [allProducts, setAllProducts] = useState<Product[]>([]);
  const [selectedProducts, setSelectedProducts] = useState<Product[]>([]);
  const [productSearchTerm, setProductSearchTerm] = useState('');
  const [loadingProducts, setLoadingProducts] = useState(false);

  // Delayed Upload State
  const [pendingCoverFile, setPendingCoverFile] = useState<File | null>(null);
  const [coverPreviewUrl, setCoverPreviewUrl] = useState<string | null>(null);
  const [draggedItemIndex, setDraggedItemIndex] = useState<number | null>(null);

  useEffect(() => {
    fetchInitialData();
    fetchStoreProducts();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id]);

  /**
   * Fetches all store products and flattens them into a list of selectable variants/products.
   */
  const fetchStoreProducts = async () => {
    try {
      setLoadingProducts(true);
      const res = await ProductService.getAll({ size: 1000 });
      
      // Flatten products and their variants into a single list
      const flattenedProducts: Product[] = [];
      
      res.content.forEach(product => {
        if (product.variants && product.variants.length > 0) {
          product.variants.forEach(variant => {
            // Create a pseudo-product for each variant to maintain compatibility with the form
            flattenedProducts.push({
              ...product,
              id: variant.id || product.id, // Use variant ID if available
              title: `${product.title} - ${variant.title || [variant.color, variant.size].filter(Boolean).join(' / ') || variant.sku}`,
              price: variant.price,
              stock: variant.stock,
              variants: [variant] // Keep only the specific variant
            } as Product);
          });
        } else {
          flattenedProducts.push(product);
        }
      });

      setAllProducts(flattenedProducts);
    } catch (err) {
      console.error('Error fetching products:', err);
    } finally {
      setLoadingProducts(false);
    }
  };

  /**
   * Fetches active blog categories and loads the current post data if editing.
   */
  const fetchInitialData = async () => {
    try {
      setInitialLoading(true);
      const catData = await BlogService.getCategories();
      setCategories(catData.filter(c => c.active));

      if (isEditing) {
        const postsData = await BlogService.getPosts();
        const current = postsData.find(p => p.id === id);
        if (current) {
          setFormData({
            title: current.title,
            content: current.content,
            coverImageUrl: current.coverImageUrl || '',
            videoUrl: current.videoUrl || '',
            categoryId: current.categoryId,
            active: current.active,
          });

          // Fetch details for selected products (can be parent product or variant)
          if (current.products && current.products.length > 0) {
            const productDetails = await Promise.all(
              [...current.products].sort((a, b) => a.position - b.position).map(async (p) => {
                try {
                  // The service handles variant IDs naturally now that the backend is updated
                  const res = await ProductService.getById(p.productId);
                  
                  // If we fetched a parent product but the requested ID was a variant,
                  // we might want to adjust the title/price for the UI
                  if (res.id !== p.productId && res.variants) {
                    const variant = res.variants.find(v => v.id === p.productId);
                    if (variant) {
                      return {
                        ...res,
                        id: variant.id!,
                        title: `${res.title} - ${variant.title || [variant.color, variant.size].filter(Boolean).join(' / ') || variant.sku}`,
                        price: variant.price,
                        stock: variant.stock,
                        variants: [variant]
                      } as Product;
                    }
                  }
                  return res;
                } catch (err) {
                  console.error(`Error fetching product ${p.productId}:`, err);
                  return null;
                }
              })
            );
            setSelectedProducts(productDetails.filter((p): p is Product => p !== null));
          }
        }
      }
    } catch {
      addToast('Erro ao carregar dados do artigo', 'error');
    } finally {
      setInitialLoading(false);
    }
  };

  const handleCategoryChange = (value: string, newName?: string) => {
    setCategoryError('');
    if (newName) {
      setNewCategoryName(newName);
      setFormData({ ...formData, categoryId: value });
    } else {
      setNewCategoryName(null);
      setFormData({ ...formData, categoryId: value });
    }
  };

  const handleFileUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    if (!file.type.startsWith('image/')) {
      addToast('Por favor, selecione um arquivo de imagem.', 'error');
      return;
    }

    const localUrl = URL.createObjectURL(file);
    setPendingCoverFile(file);
    setCoverPreviewUrl(localUrl);
    addToast('Imagem selecionada. Ela será enviada ao salvar o artigo.', 'info');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    let hasError = false;

    if (!formData.title.trim()) {
      setTitleError('O título do artigo é obrigatório.');
      hasError = true;
    } else {
      setTitleError('');
    }

    if (!formData.categoryId) {
      setCategoryError('Selecione ou crie uma categoria');
      hasError = true;
    } else {
      setCategoryError('');
    }

    if (!formData.coverImageUrl && !pendingCoverFile) {
      setCoverError('A imagem de capa é obrigatória.');
      hasError = true;
    } else {
      setCoverError('');
    }

    if (hasError) {
      addToast('Preencha todos os campos obrigatórios', 'error');
      return;
    }

    try {
      setLoading(true);
      let finalCoverUrl = formData.coverImageUrl;

      if (pendingCoverFile) {
        try {
          const uploadRes = await MediaService.upload(pendingCoverFile);
          finalCoverUrl = uploadRes.url;
        } catch (uploadErr) {
          console.error('Upload error during save:', uploadErr);
          addToast('Erro ao fazer upload da imagem de capa.', 'error');
          setLoading(false);
          return;
        }
      }

      let finalCategoryId = formData.categoryId;

      if (finalCategoryId.startsWith('NEW_') && newCategoryName) {
        try {
          const createdCategory = await BlogService.createCategory({
            name: newCategoryName,
            active: true,
          });
          finalCategoryId = createdCategory.id;
          addToast(`Categoria "${newCategoryName}" criada!`, 'success');
        } catch {
          const freshCategories = await BlogService.getCategories();
          const existing = freshCategories.find(
            (c) => c.name.toLowerCase() === newCategoryName.toLowerCase()
          );
          if (existing) {
            finalCategoryId = existing.id;
            setNewCategoryName(null);
          } else {
            addToast('Erro ao criar a categoria. Tente novamente.', 'error');
            setLoading(false);
            return;
          }
        }
      }

      // Trajetória do Dado: Garantir unicidade de ID para evitar redundância (409)
      const uniqueProducts = Array.from(new Set(selectedProducts.map(p => p.id)))
        .map(id => selectedProducts.find(p => p.id === id)!);

      // Conteúdo estrito conforme solicitado: Capa, Título, Corpo.
      const finalContent = parseVideoContent(formData.content);

      const postPayload: BlogPostRequest = { 
        ...formData, 
        content: finalContent,
        coverImageUrl: finalCoverUrl,
        categoryId: finalCategoryId,
        products: uniqueProducts.map((p, index) => ({
          productId: p.id,
          position: index
        }))
      };

      // Log de Auditoria Solicitado: Monitoramento da trajetória do dado antes da persistência
      console.log('Investigação 409 - Trajetória do Dado:', {
        postId: isEditing ? id : 'NEW',
        productIds: postPayload.products?.map(p => p.productId) || [],
        hasDuplicatesRemoved: uniqueProducts.length < selectedProducts.length
      });

      if (isEditing) {
        if (!id) throw new Error('ID do artigo não encontrado para atualização.');
        await BlogService.updatePost(id, postPayload);
        addToast('Artigo atualizado com sucesso', 'success');
      } else {
        await BlogService.createPost(postPayload);
        addToast('Artigo criado com sucesso', 'success');
      }
      navigate('/blog/posts');
    } catch (err: unknown) {
      console.error('Erro ao salvar artigo:', err);
      let errorMessage = 'Erro ao processar sua solicitação';
      
      interface ServerError {
        response?: {
          status?: number;
          data?: {
            message?: string;
            detail?: string; // RFC 7807
            title?: string;
          };
        };
      }

      const error = err as ServerError;
      
      if (error.response) {
        const { status, data } = error.response;
        if (status === 409) {
          // Captura a mensagem detalhada do DuplicateResourceException (backend)
          errorMessage = data?.detail || data?.message || 'Já existe um artigo com este título ou link.';
        } else if (data && (data.detail || data.message)) {
          errorMessage = data.detail || data.message || 'Erro no servidor';
        }
      }
      
      addToast(errorMessage, 'error');
    } finally {
      setLoading(false);
    }
  };

  if (initialLoading) return <div className="w-8 h-8 border-4 border-indigo-600 border-t-transparent rounded-full animate-spin mx-auto mt-20"></div>;

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-gray-800">
            {isEditing ? 'Editar Artigo' : 'Novo Artigo'}
          </h1>
          <p className="text-sm text-gray-500">
            Crie conteúdo rico para engajar seus clientes. Use a toolbar do editor para inserir imagens e vídeos em qualquer ponto.
          </p>
        </div>
        <button
          onClick={() => navigate('/blog/posts')}
          className="p-2 text-gray-500 hover:text-gray-900 rounded-full hover:bg-gray-100 transition"
        >
          <X className="w-5 h-5" />
        </button>
      </div>

      <form onSubmit={handleSubmit} className="bg-white rounded-xl shadow-sm border border-gray-100 p-6 space-y-6">
        {/* Cover Image */}
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-2">Imagem de Capa</label>
          {(coverPreviewUrl || formData.coverImageUrl) ? (
            <div className="relative rounded-xl overflow-hidden border border-gray-100 shadow-sm group">
              <img
                src={coverPreviewUrl || getImageUrl(formData.coverImageUrl)}
                alt="Capa do artigo"
                className="w-full h-48 object-cover group-hover:scale-105 transition-transform duration-500"
                onError={(e) => { (e.target as HTMLImageElement).src = 'https://images.unsplash.com/photo-1499750310107-5fef28a66643?w=800&auto=format&fit=crop&q=60'; }}
              />
              <div className="absolute inset-0 bg-black/20 group-hover:bg-black/40 transition-colors" />
              <div className="absolute bottom-3 right-3 flex gap-2">
                <button
                  type="button"
                  onClick={() => {
                    setFormData({ ...formData, coverImageUrl: '' });
                    setPendingCoverFile(null);
                    setCoverPreviewUrl(null);
                  }}
                  className="bg-white/90 text-red-600 px-3 py-1.5 rounded-lg text-xs font-medium hover:bg-white transition shadow-sm"
                >
                  Remover
                </button>
              </div>
            </div>
          ) : (
            <div className="relative border-2 border-dashed border-gray-200 rounded-xl p-8 flex flex-col items-center justify-center gap-3 bg-gray-50/50 hover:bg-gray-50 hover:border-indigo-300 transition-all cursor-pointer overflow-hidden min-h-[200px]">
              <input
                type="file"
                accept="image/*"
                onChange={handleFileUpload}
                className="absolute inset-0 opacity-0 cursor-pointer z-10"
                disabled={loading}
              />
              
              <div className="w-16 h-16 bg-white text-indigo-500 rounded-full flex items-center justify-center shadow-sm border border-gray-100 group-hover:scale-110 transition-transform">
                <Upload className="w-8 h-8" />
              </div>
              <div className="text-center">
                <p className="text-sm font-semibold text-gray-700">Clique para selecionar a capa</p>
                <p className="text-xs text-gray-400 mt-1">A imagem será enviada quando você salvar o artigo.</p>
              </div>
            </div>
          )}
          {coverError && <p className="mt-1 text-xs text-red-500 font-medium">{coverError}</p>}
        </div>

        {/* YouTube Video URL */}

        <div className="grid grid-cols-1 md:grid-cols-2 gap-6 pt-4 border-t border-gray-100">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Título do Artigo</label>
            <input
              type="text"
              value={formData.title}
              onChange={e => setFormData({ ...formData, title: e.target.value })}
              className="w-full px-4 py-2 border rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 bg-white text-sm text-gray-700"
              placeholder="Ex: Como usar nossos artesanatos..."
            />
            {titleError && <p className="mt-1 text-xs text-red-500 font-medium">{titleError}</p>}
          </div>

          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Categoria</label>
            <CreatableBlogCategorySelect
              categories={categories}
              value={formData.categoryId}
              onChange={handleCategoryChange}
              error={categoryError}
            />
          </div>
        </div>

        <div className="flex items-center pt-2">
          <input
            type="checkbox"
            id="active"
            checked={formData.active}
            onChange={e => setFormData({ ...formData, active: e.target.checked })}
            className="h-4 w-4 text-indigo-600 focus:ring-indigo-500 border-gray-300 rounded"
          />
          <label htmlFor="active" className="ml-2 block text-sm text-gray-900 font-medium">
            Publicar Imediatamente (Ativo)
          </label>
        </div>

        <div className="pt-4 border-t border-gray-100">
          <div className="flex items-center justify-between mb-2">
            <label className="block text-sm font-medium text-gray-700">Conteúdo do Artigo</label>
            <p className="text-xs text-gray-400">Use os ícones na barra para inserir imagens e vídeos em qualquer ponto</p>
          </div>
          <RichTextEditor
            value={formData.content}
            onChange={(content) => setFormData({ ...formData, content })}
          />
        </div>

        {/* Produtos Aplicáveis Section (Coupon Pattern) */}
        <div className="pt-8 border-t border-gray-100">
          <label className="block text-sm font-bold text-gray-800 mb-2">Produtos Aplicáveis</label>
          <div className="relative mb-2">
            <input
              type="text"
              placeholder="Buscar produto pelo nome..."
              value={productSearchTerm}
              onChange={(e) => setProductSearchTerm(e.target.value)}
              className="w-full p-2 pl-10 border rounded-xl text-sm focus:ring-2 focus:ring-indigo-500 outline-none bg-gray-50/50"
            />
            <Search className="absolute left-3.5 top-2.5 text-gray-400" size={16} />
          </div>
          <div className="border rounded-2xl max-h-[240px] overflow-y-auto divide-y bg-gray-50/30">
            {loadingProducts ? (
              <div className="p-8 text-center flex flex-col items-center">
                <Loader2 className="w-6 h-6 text-indigo-600 animate-spin mb-2" />
                <p className="text-sm text-gray-500">Carregando catálogo...</p>
              </div>
            ) : allProducts.filter((p) => !productSearchTerm || p.title?.toLowerCase().includes(productSearchTerm.toLowerCase())).length === 0 ? (
              <div className="p-8 text-center text-sm text-gray-500 italic">Nenhum produto encontrado.</div>
            ) : (
              allProducts
                .filter((p) => !productSearchTerm || p.title?.toLowerCase().includes(productSearchTerm.toLowerCase()))
                .map((product) => {
                  const isSelected = selectedProducts.some(p => p.id === product.id);
                  return (
                    <label key={product.id} className="flex items-center p-3 hover:bg-white cursor-pointer transition-colors group">
                      <input
                        type="checkbox"
                        checked={isSelected}
                        onChange={() => {
                          if (isSelected) {
                            setSelectedProducts(selectedProducts.filter(p => p.id !== product.id));
                          } else {
                            setSelectedProducts([...selectedProducts, product]);
                          }
                        }}
                        className="rounded-lg border-gray-300 text-indigo-600 focus:ring-indigo-500 mr-4 w-5 h-5 shadow-sm"
                      />
                      <div className="flex items-center gap-3 overflow-hidden">
                        <div className="w-10 h-10 rounded-lg overflow-hidden flex-shrink-0 border border-gray-100 bg-white">
                          <img src={getImageUrl(product.variants?.[0]?.imageUrl || '')} alt="" className="w-full h-full object-cover" />
                        </div>
                        <div className="flex flex-col">
                          <span className="text-xs font-black text-gray-800 uppercase tracking-tight truncate group-hover:text-indigo-600 transition-colors text-ellipsis overflow-hidden whitespace-nowrap">{product.title}</span>
                          <span className="text-[10px] text-gray-500 font-bold">{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(product.price || 0)}</span>
                        </div>
                      </div>
                    </label>
                  );
                })
            )}
          </div>
          <p className="mt-2 text-[10px] text-gray-500 font-bold uppercase tracking-widest text-right">
            {selectedProducts.length} produto(s) selecionado(s) para o carrossel
          </p>

          {/* Reordering Section (Important for Carousel) */}
          {selectedProducts.length > 0 && (
            <div className="mt-6">
              <label className="block text-[10px] font-black text-indigo-400 uppercase tracking-widest mb-3">Ordem de Exibição no Carrossel</label>
              <div 
                className="grid grid-cols-1 sm:grid-cols-2 gap-3"
                onDragOver={(e) => e.preventDefault()}
              >
                {selectedProducts.map((product, index) => (
                  <div 
                    key={product.id} 
                    draggable
                    onDragStart={() => setDraggedItemIndex(index)}
                    onDragOver={(e) => {
                      e.preventDefault();
                      if (draggedItemIndex === null || draggedItemIndex === index) return;
                      
                      const newList = [...selectedProducts];
                      const draggedItem = newList[draggedItemIndex];
                      newList.splice(draggedItemIndex, 1);
                      newList.splice(index, 0, draggedItem);
                      
                      setDraggedItemIndex(index);
                      setSelectedProducts(newList);
                    }}
                    onDragEnd={() => setDraggedItemIndex(null)}
                    className={`flex items-center p-3 bg-white border rounded-2xl shadow-sm transition-all group ${
                      draggedItemIndex === index ? 'opacity-40 border-indigo-300 scale-95' : 'border-gray-100 hover:shadow-md'
                    }`}
                  >
                    <div className="cursor-move p-2 text-gray-300 hover:text-gray-500">
                      <GripVertical className="w-4 h-4" />
                    </div>
                    <div className="w-12 h-12 bg-gray-50 rounded-lg overflow-hidden flex-shrink-0 border border-gray-100">
                      <img 
                        src={getImageUrl(product.variants?.[0]?.imageUrl || '')} 
                        alt={product.title} 
                        className="w-full h-full object-cover"
                      />
                    </div>
                    <div className="ml-3 flex-1 min-w-0">
                      <p className="text-sm font-bold text-gray-900 truncate uppercase tracking-tight">{product.title}</p>
                      <p className="text-xs text-indigo-600 font-medium">
                        {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(product.price || 0)}
                      </p>
                    </div>
                    <div className="flex items-center gap-2">
                      <div className="flex flex-col gap-1">
                        <button
                          type="button"
                          disabled={index === 0}
                          onClick={() => {
                            const newList = [...selectedProducts];
                            [newList[index - 1], newList[index]] = [newList[index], newList[index - 1]];
                            setSelectedProducts(newList);
                          }}
                          className="p-1 hover:bg-gray-100 rounded text-gray-400 disabled:opacity-30"
                          title="Mover para cima"
                        >
                          <ArrowUp className="w-3 h-3" />
                        </button>
                        <button
                          type="button"
                          disabled={index === selectedProducts.length - 1}
                          onClick={() => {
                            const newList = [...selectedProducts];
                            [newList[index + 1], newList[index]] = [newList[index], newList[index + 1]];
                            setSelectedProducts(newList);
                          }}
                          className="p-1 hover:bg-gray-100 rounded text-gray-400 disabled:opacity-30"
                          title="Mover para baixo"
                        >
                          <ArrowDown className="w-3 h-3" />
                        </button>
                      </div>
                      <button
                        type="button"
                        onClick={() => setSelectedProducts(selectedProducts.filter(p => p.id !== product.id))}
                        className="p-2 text-red-400 hover:text-red-600 hover:bg-red-50 rounded-xl transition-all"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>

        <div className="flex justify-between pt-6 border-t border-gray-100">
          <button
            type="button"
            onClick={() => {
              console.log('[DEBUG] Preview Content:', formData.content);
              setPreviewOpen(true);
            }}
            className="inline-flex items-center px-4 py-2 border border-indigo-600 rounded-lg shadow-sm text-sm font-medium text-indigo-600 bg-white hover:bg-indigo-50 transition"
          >
            <Eye className="w-4 h-4 mr-2" />
            Visualizar
          </button>
          <div className="flex gap-4">
            <button
              type="button"
              onClick={() => navigate('/blog/posts')}
              className="px-6 py-2 border rounded-lg shadow-sm text-sm font-medium text-gray-700 bg-white hover:bg-gray-50 transition"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={loading}
              className="inline-flex items-center px-6 py-2 border border-transparent rounded-lg shadow-sm text-sm font-medium text-white bg-indigo-600 hover:bg-indigo-700 disabled:opacity-50 transition"
            >
              <Save className="w-4 h-4 mr-2" />
              {loading ? 'Salvando...' : 'Salvar Artigo'}
            </button>
          </div>
        </div>
      </form>

      {/* Preview Modal */}
      {previewOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm">
          <div className="bg-white rounded-xl shadow-2xl w-full max-w-4xl max-h-[90vh] flex flex-col overflow-hidden">
            <div className="px-6 py-4 border-b flex justify-between items-center bg-gray-50">
              <h2 className="text-xl font-bold text-gray-800 flex items-center gap-2">
                <Eye className="text-indigo-600" />
                Pré-visualização do Artigo
              </h2>
              <button onClick={() => setPreviewOpen(false)} className="text-gray-500 hover:text-gray-900 p-2 rounded-full hover:bg-gray-200 transition">
                <X className="w-5 h-5" />
              </button>
            </div>
            <div className="overflow-y-auto w-full">
              {/* Cover Image Preview */}
              {(coverPreviewUrl || formData.coverImageUrl) && (
                <div className="w-full h-64 overflow-hidden">
                  <img src={coverPreviewUrl || getImageUrl(formData.coverImageUrl)} alt="Capa" className="w-full h-full object-cover" />
                </div>
              )}

              <div className="p-8 prose prose-indigo max-w-none break-words" style={{ wordBreak: 'break-word', overflowWrap: 'break-word' }}>
                <h1 className="text-4xl font-extrabold text-gray-900 mb-6 font-serif">
                  {formData.title || 'Título do seu artigo aparecerá aqui'}
                </h1>

                {/* Corpo do Artigo */}
                <div
                  className="mt-6 text-gray-800 leading-relaxed text-lg break-words [&_iframe]:w-full [&_iframe]:aspect-video [&_iframe]:rounded-xl [&_iframe]:my-6 [&_iframe]:shadow-lg [&_iframe]:border [&_iframe]:border-gray-100"
                  style={{ wordBreak: 'break-word', overflowWrap: 'break-word' }}
                >
                  <div 
                    className="ql-editor prose prose-indigo max-w-none break-words" 
                    dangerouslySetInnerHTML={{ __html: parseVideoContent(formData.content) || '<p class="text-gray-400 italic">O conteúdo que você escrever aparecerá aqui...</p>' }} 
                  />
                </div>
              </div>
            </div>
            <div className="p-4 border-t bg-gray-50 flex justify-end">
              <button
                type="button"
                onClick={() => setPreviewOpen(false)}
                className="px-6 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition shadow-sm font-medium"
              >
                Voltar à Edição
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
