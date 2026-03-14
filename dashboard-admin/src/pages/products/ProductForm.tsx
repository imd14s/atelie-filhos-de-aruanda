import { useState, useEffect, useCallback } from 'react';
import { useForm, type Resolver } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { z } from 'zod';
import { useNavigate, useParams } from 'react-router-dom';
import { ProductService } from '../../services/ProductService';
import { CategoryService } from '../../services/CategoryService';
import { VariantsManager } from '../../components/products/VariantsManager';
import { MediaGallery } from '../../components/products/MediaGallery';
import { CreatableCategorySelect } from '../../components/products/CreatableCategorySelect';
import { ChevronLeft, Save, Plus, Wand2 } from 'lucide-react';
import type { ProductMedia, ProductVariant, CreateProductDTO } from '../../types/product';
import type { Category } from '../../types/category';
import type { AdminServiceProvider } from '../../types/store-settings';
import { AdminProviderService } from '../../services/AdminProviderService';
import Button from '../../components/ui/Button';
import { useToast } from '../../context/ToastContext';
import { RichTextEditor } from '../../components/common/RichTextEditor';

const schema = z.object({
  category: z.string().min(1, 'Categoria é obrigatória'),
  tenantId: z.string(),
  marketplaceIds: z.array(z.string()).optional(),
  weight: z.number().optional().default(0),
  height: z.number().optional().default(0),
  width: z.number().optional().default(0),
  length: z.number().optional().default(0),
});

type FormData = z.infer<typeof schema>;

export function ProductForm() {
  const navigate = useNavigate();
  const { id } = useParams();
  const { addToast } = useToast();

  // Product-level states
  const [categories, setCategories] = useState<Category[]>([]);
  const [marketplaces, setMarketplaces] = useState<AdminServiceProvider[]>([]);
  const [selectedMarketplaces, setSelectedMarketplaces] = useState<string[]>([]);
  const [allMedia, setAllMedia] = useState<ProductMedia[]>([]);

  // Step-by-step Variant states
  const [variants, setVariants] = useState<ProductVariant[]>([]);
  const [currentMedia, setCurrentMedia] = useState<ProductMedia[]>([]);
  const [newCategoryName, setNewCategoryName] = useState<string | null>(null); // holds the typed name if dynamic
  const [editingVariantId, setEditingVariantId] = useState<string | null>(null);
  const [parentVariantId, setParentVariantId] = useState<string | undefined>(undefined);

  interface VariantInput {
    id?: string;
    title: string;
    description: string;
    color: string;
    size: string;
    sku: string;
    price: string;
    stock: string;
    weight: string;
    height: string;
    width: string;
    length: string;
    originalPrice: string;
  }

  const [variantInput, setVariantInput] = useState<VariantInput>({
    title: '',
    description: '',
    color: '',
    size: '',
    sku: '',
    originalPrice: '',
    price: '',
    stock: '',
    weight: '',
    height: '',
    width: '',
    length: ''
  });

  const [isGeneratingAI, setIsGeneratingAI] = useState(false);
  const [isSaving, setIsSaving] = useState(false);

  const { register, handleSubmit, reset, setValue, getValues, watch, formState: { errors } } = useForm<FormData>({
    resolver: zodResolver(schema) as unknown as Resolver<FormData>,
    defaultValues: {
      tenantId: '1',
      category: '',
      weight: 0,
      height: 0,
      width: 0,
      length: 0,
      marketplaceIds: [],
    }
  });

  const CHANNEL_ICONS: Record<string, string> = {
    'mercadolivre': 'https://http2.mlstatic.com/frontend-assets/ui-navigation/5.21.3/mercadolibre/favicon.svg',
    'tiktok': 'https://upload.wikimedia.org/wikipedia/en/a/a9/TikTok_logo.svg',
    'LOJA_VIRTUAL': '/logo.png'
  };

  const loadMarketplaces = useCallback(async () => {
    try {
      const data = await AdminProviderService.listProviders();
      const dbMarketplaces = data.filter(p => p.serviceType === 'MARKETPLACE' && p.enabled);
      setMarketplaces(dbMarketplaces);

      if (!id) {
        const ecommerce = dbMarketplaces.find(p => p.code === 'LOJA_VIRTUAL');
        if (ecommerce) {
          setSelectedMarketplaces([ecommerce.id]);
        }
      }
    } catch (error) {
      console.error('Erro ao carregar marketplaces', error);
    }
  }, [id]);

  const loadCategories = useCallback(async () => {
    try {
      const data = await CategoryService.getAll();
      setCategories(data);
    } catch (error) {
      console.error('Erro ao carregar categorias:', error);
    }
  }, []);

  const loadProduct = useCallback(async () => {
    if (!id) return;
    try {
      const product = await ProductService.getById(id);
      reset({
        category: product.category,
        tenantId: product.tenantId || '1',
        marketplaceIds: product.marketplaceIds || [],
      });
      if (product.variants && product.variants.length > 0) {
        setVariants(product.variants);
        const firstVariant = product.variants[0];
        setVariantInput({
          title: firstVariant.title || '',
          description: firstVariant.description || '',
          price: firstVariant.price?.toString() || '',
          originalPrice: firstVariant.originalPrice?.toString() || '',
          sku: firstVariant.sku || '',
          stock: firstVariant.stock?.toString() || '',
          color: firstVariant.color || '',
          size: firstVariant.size || '',
          weight: firstVariant.weight?.toString() || '',
          height: firstVariant.height?.toString() || '',
          width: firstVariant.width?.toString() || '',
          length: firstVariant.length?.toString() || ''
        });
        if (firstVariant.id) setEditingVariantId(firstVariant.id);
        if (firstVariant.media) setCurrentMedia(firstVariant.media);
      }
      if (product.media) {
        setAllMedia(product.media);
      }
      
      if (product.marketplaceIds) setSelectedMarketplaces(product.marketplaceIds);
      if (product.parentVariantId) setParentVariantId(product.parentVariantId);
    } catch (error) {
      console.error('Erro ao carregar produto', error);
    }
  }, [id, reset]);


  useEffect(() => {
    loadCategories();
    loadMarketplaces();
    if (id) {
      loadProduct();
    }
  }, [id, loadCategories, loadMarketplaces, loadProduct]);

  // Sincronização Raiz -> Variantes (Herança) removida em favor de independência total de títulos/descrições
  // conforme solicitado. O formulário principal agora atua como o editor da variante selecionada.

  const handleGenerateDescription = async () => {
    const title = variantInput.title;
    if (!title) return addToast('Preencha o título da variante primeiro.', 'info');

    const mainImage = currentMedia.find(m => m.isMain) ?? currentMedia[0];
    const imageUrl = mainImage?.url;

    if (!imageUrl) {
      addToast('É necessário adicionar uma imagem da variante atual para gerar as informações via IA.', 'info');
      return;
    }

    setIsGeneratingAI(true);
    try {
      const productInfo = await ProductService.generateDescription(title, imageUrl);
      if (!productInfo?.description) throw new Error('Descrição vazia retornada.');
      setVariantInput(prev => ({
        ...prev,
        description: productInfo.description,
        title: productInfo.title ?? prev.title
      }));
    } catch (error: unknown) {
      console.error('Erro IA:', error);
      const err = error as { response?: { data?: { error?: string, message?: string } }, message?: string };
      const msg = err.response?.data?.error ?? err.response?.data?.message ?? err.message ?? 'Erro desconhecido.';
      if (confirm(`Atenção: ${msg}\n\nVerifique as imagens anexadas ou se a Chave IA é válida nas Configurações.\nDeseja ir para configurações agora?`)) {
        navigate('/settings/ai');
      }
    } finally {
      setIsGeneratingAI(false);
    }
  };

  const handleEditVariant = (variant: ProductVariant) => {
    setEditingVariantId(variant.id!);
    setVariantInput({
      title: variant.title || '',
      description: variant.description || '',
      color: variant.color || '',
      size: variant.size || '',
      sku: variant.sku || '',
      originalPrice: variant.originalPrice?.toString() || '',
      price: variant.price?.toString() || '',
      stock: variant.stock?.toString() || '',
      weight: variant.weight?.toString() || '',
      height: variant.height?.toString() || '',
      width: variant.width?.toString() || '',
      length: variant.length?.toString() || ''
    });

    // Atualiza apenas as mídias específicas da variante
    if (variant.media && variant.media.length > 0) {
      // Garante que, se houver um imageUrl no objeto da variante, 
      // o item correspondente na lista de mídias esteja marcado como isMain
      const mediaWithMain = variant.media.map(m => ({
        ...m,
        isMain: variant.imageUrl ? m.url === variant.imageUrl : m.isMain
      }));
      
      // Se ainda não houver um isMain, tenta encontrar a primeira imagem (não vídeo)
      const hasMain = mediaWithMain.some(m => m.isMain);
      if (!hasMain) {
        const firstImageIndex = mediaWithMain.findIndex(m => m.type === 'IMAGE');
        if (firstImageIndex !== -1) {
          mediaWithMain[firstImageIndex].isMain = true;
        }
      }
      
      setCurrentMedia(mediaWithMain);
    } else if (variant.imageUrl) {
      const existingMedia = allMedia.find(m => m.url === variant.imageUrl);
      if (existingMedia) {
        setCurrentMedia([{ ...existingMedia, isMain: true }]);
      } else {
        setCurrentMedia([{ id: variant.imageUrl, url: variant.imageUrl, isMain: true, type: 'IMAGE', isCover: false }]);
      }
    } else {
      setCurrentMedia([]);
    }
  };

  const handleAddVariant = () => {
    // Inheritance logic
    const firstVariant = variants.length > 0 ? variants[0] : null;
    const isFirstVariant = variants.length === 0 || (editingVariantId != null && variants.length > 0 && variants[0].id === editingVariantId);

    // Se for a primeira variante (Pai), título e descrição são obrigatórios
    if (variants.length === 0 || (editingVariantId != null && variants.length > 0 && variants[0].id === editingVariantId)) {
      if (!variantInput.title?.trim()) {
        addToast("O título é obrigatório para a primeira variante.", "error");
        return;
      }
      if (!variantInput.description?.trim()) {
        addToast("A descrição é obrigatória para a primeira variante.", "error");
        return;
      }
      
      const vW = variantInput.weight;
      const vH = variantInput.height;
      const vWi = variantInput.width;
      const vL = variantInput.length;

      if (!vW || Number(vW) <= 0 || !vH || Number(vH) <= 0 || !vWi || Number(vWi) <= 0 || !vL || Number(vL) <= 0) {
        addToast("Peso, Altura, Largura e Comprimento são obrigatórios para a primeira variante.", "error");
        return;
      }
    }

    const finalPrice = variantInput.price === ''
      ? (firstVariant ? firstVariant.price : 0)
      : Number(variantInput.price);

    const finalOriginalPrice = variantInput.originalPrice === ''
      ? (firstVariant ? firstVariant.originalPrice : undefined)
      : Number(variantInput.originalPrice) || undefined;

    if (finalOriginalPrice && finalPrice >= finalOriginalPrice) {
      addToast("O Preço promocional deve ser menor ou igual ao Preço Original.", "error");
      return;
    }

    const skuTrimmed = variantInput.sku.trim();
    if (skuTrimmed !== '' && variants.some(v => v.sku === skuTrimmed && v.id !== editingVariantId)) {
      addToast(`O SKU "${skuTrimmed}" já está em uso em outra variante deste produto.`, "error");
      return;
    }

    const finalStock = variantInput.stock === ''
      ? (firstVariant ? firstVariant.stock : 0)
      : Number(variantInput.stock);

    const finalColor = variantInput.color.trim() === ''
      ? (firstVariant ? firstVariant.color : '')
      : variantInput.color.trim();

    const finalSize = variantInput.size.trim() === ''
      ? (firstVariant ? firstVariant.size : '')
      : variantInput.size.trim();

    // Validação de Título e Descrição (Obrigatórios para todas as variantes)
    if (!variantInput.title.trim()) {
      addToast("O título é obrigatório para cada variante.", "error");
      return;
    }

    // Validação de Mídia
    if (currentMedia.length === 0) {
      addToast("Pelo menos uma imagem deve ser marcada como principal.", "error");
      return;
    }

    let mainImage = currentMedia.find(m => m.isMain);
    if (!mainImage) {
      mainImage = currentMedia.find(m => m.type === 'IMAGE');
      if (!mainImage) {
        addToast("Pelo menos uma imagem deve ser marcada como principal.", "error");
        return;
      }
    }

    if (mainImage.type === 'VIDEO') {
      addToast("Um vídeo não pode ser definido como imagem de capa.", "error");
      return;
    }

    // Herdando dimensões e info básica se vazio
    const variant: ProductVariant = {
      id: editingVariantId ?? crypto.randomUUID(),
      sku: skuTrimmed,
      title: variantInput.title.trim(),
      description: variantInput.description.trim(),
      price: finalPrice,
      originalPrice: finalOriginalPrice,
      stock: finalStock,
      weight: variantInput.weight === '' ? (isFirstVariant ? Number(getValues('weight')) : (firstVariant?.weight || 0)) : Number(variantInput.weight),
      height: variantInput.height === '' ? (isFirstVariant ? Number(getValues('height')) : (firstVariant?.height || 0)) : Number(variantInput.height),
      width: variantInput.width === '' ? (isFirstVariant ? Number(getValues('width')) : (firstVariant?.width || 0)) : Number(variantInput.width),
      length: variantInput.length === '' ? (isFirstVariant ? Number(getValues('length')) : (firstVariant?.length || 0)) : Number(variantInput.length),
      size: finalSize || 'Unico',
      color: finalColor || '',
      imageUrl: mainImage ? mainImage.url : '',
      media: currentMedia.map(m => ({ 
        ...m, 
        // Garante que o isMain da lista de mídia seja o mesmo que definimos no imageUrl da variante
        isMain: mainImage ? m.url === mainImage.url : false
      }))
    };

    // Store media securely for final payload
    setAllMedia(prev => {
      const newArr = [...prev];
      for (const m of currentMedia) {
        if (!newArr.some(ext => ext.url === m.url)) newArr.push(m);
      }
      return newArr;
    });

    if (editingVariantId) {
      setVariants(prev => prev.map(v => v.id === editingVariantId ? variant : v));
      setEditingVariantId(null);
    } else {
      setVariants(prev => {
        const newVariants = [...prev, variant];
        // Se for a primeira variante sendo adicionada, define ela como pai automaticamente
        // Mas fazemos isso fora do updater para evitar side-effects
        return newVariants;
      });
      
      if (variants.length === 0 && !parentVariantId) {
        setParentVariantId(variant.id);
      }
    }

    // Clear variant inputs and media - EXREPT price/stock/dims as per specs, 
    // but ALWAYS clear title/desc to avoid overlap between variants
    setVariantInput({ 
      ...variantInput, 
      title: '',
      description: '',
      sku: '', 
      originalPrice: '' 
    });
    setCurrentMedia([]);
    setEditingVariantId(null);
  };

  const handleVariantsChange = (newVariants: ProductVariant[]) => {
    setVariants(newVariants);
    
    // Se a variante pai foi removida ou não está mais na lista, limpa ou redefine para a primeira disponível
    if (parentVariantId && !newVariants.some(v => v.id === parentVariantId)) {
      if (newVariants.length > 0) {
        setParentVariantId(newVariants[0].id);
      } else {
        setParentVariantId(undefined);
      }
    }
  };

  const onCategoryChange = (val: string, newName?: string) => {
    if (val.startsWith('NEW_') && newName) {
      setNewCategoryName(newName);
      setValue('category', val, { shouldValidate: true }); // Temporary ID
    } else {
      setNewCategoryName(null);
      setValue('category', val, { shouldValidate: true });
    }
  };

  const onSubmit = async (data: FormData) => {
    setIsSaving(true);
    try {
      let finalCategoryId = data.category;

      // Handle dynamic category creation right before saving the product
      if (finalCategoryId.startsWith('NEW_') && newCategoryName) {
        try {
          const createdCat = await CategoryService.create({ name: newCategoryName, active: true });
          finalCategoryId = createdCat.id;
        } catch (e: unknown) {
          const axiosErr = e as { response?: { status?: number } };
          if (axiosErr.response?.status === 409) {
            // Categoria já existe — buscar pelo nome na lista atualizada
            const freshCategories = await CategoryService.getAll();
            setCategories(freshCategories);
            const existing = freshCategories.find(
              (c) => c.name.toLowerCase() === newCategoryName.toLowerCase()
            );
            if (existing) {
              finalCategoryId = existing.id;
              setNewCategoryName(null);
              setValue('category', existing.id);
            } else {
              addToast('Categoria já existe mas não foi encontrada. Selecione manualmente.', 'error');
              setIsSaving(false);
              return;
            }
          } else {
            console.error("Falha ao criar nova categoria", e);
            addToast('Erro ao criar a nova categoria. Tente novamente.', 'error');
            setIsSaving(false);
            return;
          }
        }
      }

      // If user forgot to add variant but filled something, alert them or auto add?
      let finalVariants = [...variants];
      
      if (variantInput.title.trim()) {
        const currentId = editingVariantId || variantInput.id;
        const pendingVariant: ProductVariant = {
          id: currentId || crypto.randomUUID(),
          title: variantInput.title.trim(),
          description: (variantInput.description || '').trim(),
          price: parseFloat(variantInput.price) || 0,
          originalPrice: variantInput.originalPrice ? parseFloat(variantInput.originalPrice) : undefined,
          sku: variantInput.sku.trim(),
          stock: parseInt(variantInput.stock) || 0,
          color: variantInput.color,
          size: variantInput.size,
          weight: parseFloat(variantInput.weight) || 0,
          height: parseFloat(variantInput.height) || 0,
          width: parseFloat(variantInput.width) || 0,
          length: parseFloat(variantInput.length) || 0,
          media: currentMedia
        };

        if (currentId && finalVariants.some(v => v.id === currentId)) {
          finalVariants = finalVariants.map(v => v.id === currentId ? pendingVariant : v);
        } else {
          // Check for SKU duplicity even in auto-sync to avoid creating a new variant with existing SKU
          const isSkuDup = pendingVariant.sku && finalVariants.some(v => v.sku === pendingVariant.sku);
          const isTitleDup = finalVariants.some(v => v.title === pendingVariant.title);
          
          if (!isSkuDup && !isTitleDup) {
            finalVariants.push(pendingVariant);
          } else if (currentId) {
             // If we have an ID but it wasn't in finalVariants, we should probably add it 
             // but title/sku checks above are safer.
          }
        }
      }

      // FINAL SAFETY CHECK: Duplicate SKUs in the whole list
      const skuSet = new Set<string>();
      for (const v of finalVariants) {
        if (v.sku && v.sku.trim()) {
          if (skuSet.has(v.sku.trim())) {
            addToast(`SKU Duplicado na lista: ${v.sku}. Cada variante deve ter um SKU único.`, 'error');
            setIsSaving(false);
            return;
          }
          skuSet.add(v.sku.trim());
        }
      }

      if (finalVariants.length === 0) {
        if (!confirm("Você não adicionou nenhuma variante à lista clicando no botão 'Adicionar'. Deseja salvar um produto sem variantes ou voltar e clicar em Adicionar?")) {
          setIsSaving(false);
          return;
        }
      }

      // Preparar mídias para envio
      let sortedMedia = [...allMedia];

      // Se não houver capa definida explicitamente no produto pai,
      // tenta pegar da primeira variante que tenha imagem
      const hasExplicitMain = sortedMedia.some(m => m.isMain);
      if (!hasExplicitMain && finalVariants.length > 0) {
        const firstVariantWithMedia = finalVariants.find(v => v.media && v.media.length > 0);
        if (firstVariantWithMedia && firstVariantWithMedia.media && firstVariantWithMedia.media[0]) {
          const variantMainMediaUrl = firstVariantWithMedia.media[0].url;
          const mediaIndex = sortedMedia.findIndex(m => m.url === variantMainMediaUrl);

          if (mediaIndex !== -1) {
            sortedMedia = sortedMedia.map((m, i) => ({ ...m, isMain: i === mediaIndex }));
          }
        }
      }

      // As per backend logic, product base fields takes the first variant if price/stock are 0
      const firstV = finalVariants.length > 0 ? finalVariants[0] : null;
      const basePrice = firstV ? parseFloat(firstV.price?.toString() || '0') : 0;
      const baseOriginalPrice = firstV ? (firstV.originalPrice ? parseFloat(firstV.originalPrice.toString()) : undefined) : undefined;
      const baseWeight = firstV ? parseFloat(firstV.weight?.toString() || '0') : 0;
      const baseHeight = firstV ? parseFloat(firstV.height?.toString() || '0') : 0;
      const baseWidth = firstV ? parseFloat(firstV.width?.toString() || '0') : 0;
      const baseLength = firstV ? parseFloat(firstV.length?.toString() || '0') : 0;

      // Identifica a URL da imagem de capa (isMain)
      const mainMedia = sortedMedia.find(m => m.isMain);
      const mainImageUrl = mainMedia?.url ?? (sortedMedia.length > 0 ? sortedMedia[0].url : '');

      const payload = {
        ...data,
        category: finalCategoryId,
        price: basePrice,
        originalPrice: baseOriginalPrice,
        active: true,
        stock: 0,
        variants: finalVariants,
        imageUrl: mainImageUrl,
        weight: baseWeight,
        height: baseHeight,
        width: baseWidth,
        length: baseLength,
        media: sortedMedia,
        marketplaceIds: selectedMarketplaces,
        parentVariantId: parentVariantId,
      } as unknown as CreateProductDTO;

      try {
        if (id) {
          await ProductService.update(id, payload);
          addToast('Produto atualizado com sucesso!', 'success');
        } else {
          await ProductService.create(payload);
          addToast('Produto criado com sucesso!', 'success');
        }
        navigate('/products');
      } catch (error: unknown) {
        console.error('Erro ao salvar produto', error);

        interface BackendError {
          detail?: string;
          message?: string;
          error?: string;
          title?: string;
        }

        const axiosError = error as { response?: { status?: number; data?: BackendError }; message?: string };
        const status = axiosError.response?.status;
        const responseData = axiosError.response?.data;
        
        // RFC 7807 uses 'detail', Spring Boot often uses 'message' or 'error'
        const backendMsg = responseData?.detail || responseData?.message || responseData?.error || responseData?.title || axiosError.message || '';
        console.error('DEBUG: Erro 409 detectado. Detalhes do backend:', backendMsg);
        console.error('DEBUG: Corpo completo do erro:', responseData);
        
        // Tratamento para erro 409 (Conflict)
        if (status === 409) {
          let userFriendlyMsg = `Conflito de dados: ${backendMsg}`;

          if (backendMsg.toLowerCase().includes('sku')) {
            userFriendlyMsg = 'Este SKU já está em uso por outro produto ou variante.';
          } else if (backendMsg.toLowerCase().includes('slug')) {
            userFriendlyMsg = 'O link (slug) deste produto já existe. Tente mudar o nome.';
          } else if (backendMsg.toLowerCase().includes('categoria')) {
            userFriendlyMsg = 'Conflito com a categoria selecionada.';
          }

          addToast(userFriendlyMsg, 'error');
        } else {
          addToast(`Erro ao salvar produto: ${backendMsg || 'Verifique os campos e tente novamente.'}`, 'error');
        }
      } finally {
        setIsSaving(false);
      }
    } catch (error) {
      console.error('Erro na preparação do formulário', error);
      addToast('Ocorreu um erro ao preparar os dados do produto.', 'error');
      setIsSaving(false);
    }
  };


  return (
    <div className="space-y-6 pb-20">
      <div className="flex items-center gap-4">
        <button 
          onClick={() => navigate('/products')} 
          className="p-2 hover:bg-gray-100 rounded-full"
          aria-label="Voltar para lista"
        >
          <ChevronLeft />
        </button>
        <div>
          <h1 className="text-2xl font-bold text-gray-800">{id ? 'Editar Produto' : 'Novo Produto'}</h1>
          <p className="text-gray-500">Cadastro passo-a-passo de Informações e Variantes</p>
        </div>
      </div>

      <form onSubmit={handleSubmit(onSubmit, (err) => console.log('REACT_HOOK_FORM_FAILS', err))} className="space-y-6">

        {/* Passo 1 - Mídia & Imagens */}
        <div className="bg-white p-6 rounded-xl shadow-sm border border-gray-100">
          <div className="mb-4 text-sm text-indigo-600 bg-indigo-50 p-3 rounded border border-indigo-100 italic">
            Para adicionar um produto com múltiplas variantes e fotos distintas: anexe primeiro as fotos de uma cor/modelo, preencha os dados abaixo e clique em <b>"Adicionar"</b>. A galeria será limpa para você subir as fotos da próxima variação! A foto principal da Categoria se torna a Capa da variante.
          </div>
          <h2 className="font-semibold text-lg text-gray-800 border-b pb-2 mb-4">Mídia & Imagens da Variante Atual</h2>
          <MediaGallery media={currentMedia} onChange={setCurrentMedia} />
        </div>

        {/* Passo 2 - Informações Básicas & Variantes */}
        <div className="bg-white p-6 rounded-xl shadow-sm border border-gray-100 space-y-6">
          <h2 className="font-semibold text-lg text-gray-800 border-b pb-2">Informações Básicas & Variantes</h2>

          {/* Dados Gerais (Retidos após Adicionar) */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4 bg-gray-50 p-4 rounded border">
            <div className="col-span-2 md:col-span-1">
              <label htmlFor="title" className="block text-sm font-medium text-gray-700 mb-1">Título da Variante</label>
              <input 
                id="title" 
                value={variantInput.title}
                onChange={e => setVariantInput({ ...variantInput, title: e.target.value })}
                className="w-full p-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 bg-white" 
                placeholder="Ex: Vestido Amarelo Ogum P" 
              />
            </div>

            <div className="col-span-2 md:col-span-1">
              <input type="hidden" {...register('category')} />
              <label htmlFor="category" className="block text-sm font-medium text-gray-700 mb-1">Categoria</label>
              <CreatableCategorySelect
                categories={categories}
                value={watch('category')}
                onChange={onCategoryChange}
                error={errors.category?.message}
              />
              {errors.category && (
                <span className="text-red-500 text-xs mt-1 block">{errors.category.message}</span>
              )}
            </div>

            <div className="col-span-2">
              <div className="flex justify-between items-center mb-1">
                <label htmlFor="description" className="block text-sm font-medium text-gray-700">Descrição da Variante</label>
                <Button
                  type="button"
                  onClick={handleGenerateDescription}
                  isLoading={isGeneratingAI}
                  variant="secondary"
                  size="sm"
                  className="bg-indigo-100 text-indigo-700 hover:bg-indigo-200 border-none"
                  title="Utiliza a imagem principal em anexo acima para gerar detalhes"
                >
                  <Wand2 size={14} /> {isGeneratingAI ? 'Gerando...' : 'Gerar informações por IA'}
                </Button>
              </div>
              <RichTextEditor
                value={variantInput.description}
                onChange={(val) => {
                  setVariantInput(prev => ({ ...prev, description: val }));
                }}
                placeholder="Descreva os detalhes específicos desta variação..."
              />
            </div>
          </div>


          {/* Dados Específicos da Variante (Preservados após Adicionar) */}
          <div className="grid grid-cols-2 md:grid-cols-6 gap-3 pt-2">

            <div className="col-span-1 border-l-2 border-indigo-200 pl-2">
              <label htmlFor="variant-color" className="text-xs text-gray-500 mb-1 block">Cor <span className="text-gray-400 italic font-mono">(ex: Ouro)</span></label>
              <input
                id="variant-color"
                className="w-full p-2 text-sm border rounded bg-white"
                value={variantInput.color}
                onChange={e => {
                  setVariantInput({ ...variantInput, color: e.target.value });
                }}
                placeholder="Vazio p/ herdar"
              />
            </div>
            <div className="col-span-1 border-l-2 border-indigo-200 pl-2">
              <label htmlFor="variant-size" className="text-xs text-gray-500 mb-1 block">Tamanho <span className="text-gray-400 italic font-mono">(ex: P)</span></label>
              <input
                id="variant-size"
                className="w-full p-2 text-sm border rounded bg-white"
                value={variantInput.size}
                onChange={e => setVariantInput({ ...variantInput, size: e.target.value })}
                placeholder="Vazio p/ herdar"
              />
            </div>
            <div className="col-span-1 border-l-2 border-amber-200 pl-2">
              <label htmlFor="variant-original-price" className="text-xs text-gray-400 mb-1 block line-through">De (R$)</label>
              <input
                id="variant-original-price"
                type="number"
                step="0.01"
                className="w-full p-2 text-sm border rounded bg-white"
                value={variantInput.originalPrice}
                onChange={e => setVariantInput({ ...variantInput, originalPrice: e.target.value })}
                placeholder="Vazio p/ herdar"
              />
            </div>
            <div className="col-span-1 border-l-2 border-amber-500 pl-2">
              <label htmlFor="variant-price" className="text-xs text-gray-800 font-bold mb-1 block">Por (R$)</label>
              <input
                id="variant-price"
                type="number"
                step="0.01"
                className="w-full p-2 text-sm border rounded bg-white"
                value={variantInput.price}
                onChange={e => setVariantInput({ ...variantInput, price: e.target.value })}
                placeholder="0.00 (ou herdar)"
              />
            </div>
            <div className="col-span-1 border-l-2 border-amber-200 pl-2">
              <label htmlFor="variant-stock" className="text-xs text-gray-500 mb-1 block">Qtde. Estoque</label>
              <input
                id="variant-stock"
                type="number"
                className="w-full p-2 text-sm border rounded bg-white"
                value={variantInput.stock}
                onChange={e => setVariantInput({ ...variantInput, stock: e.target.value })}
                placeholder="0 (ou herdar)"
              />
            </div>
            <div className="col-span-1 border-l-2 border-gray-200 pl-2">
              <label htmlFor="variant-sku" className="text-xs text-gray-500 mb-1 block">SKU</label>
              <input
                id="variant-sku"
                className="w-full p-2 text-sm border rounded bg-white"
                value={variantInput.sku}
                onChange={e => setVariantInput({ ...variantInput, sku: e.target.value })}
                placeholder="Auto"
              />
            </div>

            {/* Campos de Peso e Dimensões por Variante */}
            <div className="col-span-1 border-l-2 border-blue-500 pl-2">
              <label htmlFor="variant-weight" className="text-xs text-gray-500 mb-1 block">Peso (g)</label>
              <input
                id="variant-weight"
                type="number"
                className="w-full p-2 text-sm border rounded bg-white"
                value={variantInput.weight}
                onChange={e => setVariantInput({ ...variantInput, weight: e.target.value })}
                placeholder="Herança"
              />
            </div>
            <div className="col-span-1 border-l-2 border-blue-200 pl-2">
              <label htmlFor="variant-height" className="text-xs text-gray-500 mb-1 block">Alt. (cm)</label>
              <input
                id="variant-height"
                type="number"
                className="w-full p-2 text-sm border rounded bg-white"
                value={variantInput.height}
                onChange={e => setVariantInput({ ...variantInput, height: e.target.value })}
                placeholder="Herança"
              />
            </div>
            <div className="col-span-1 border-l-2 border-blue-200 pl-2">
              <label htmlFor="variant-width" className="text-xs text-gray-500 mb-1 block">Larg. (cm)</label>
              <input
                id="variant-width"
                type="number"
                className="w-full p-2 text-sm border rounded bg-white"
                value={variantInput.width}
                onChange={e => setVariantInput({ ...variantInput, width: e.target.value })}
                placeholder="Herança"
              />
            </div>
            <div className="col-span-1 border-l-2 border-blue-100 pl-2">
              <label htmlFor="variant-length" className="text-xs text-gray-500 mb-1 block">Comp. (cm)</label>
              <input
                id="variant-length"
                type="number"
                className="w-full p-2 text-sm border rounded bg-white"
                value={variantInput.length}
                onChange={e => setVariantInput({ ...variantInput, length: e.target.value })}
                placeholder="Herança"
              />
            </div>

            <div className="col-span-2 md:col-span-2 flex justify-end mt-2 items-center gap-3">
              {editingVariantId && (
                <Button
                  type="button"
                  onClick={() => {
                    setEditingVariantId(null);
                    setVariantInput({
                      title: '',
                      description: '',
                      color: '',
                      size: '',
                      sku: '',
                      originalPrice: '',
                      price: '',
                      stock: '',
                      weight: '',
                      height: '',
                      width: '',
                      length: '',
                    });
                    setCurrentMedia([]);
                  }}
                  variant="ghost"
                >
                  Cancelar
                </Button>
              )}
              <Button
                type="button"
                onClick={handleAddVariant}
                variant="primary"
                size="sm"
                data-testid="save-variant-btn"
              >
                {editingVariantId ? <Save size={16} /> : <Plus size={16} />}
                {editingVariantId ? 'Atualizar Variante' : 'Adicionar Variante'}
              </Button>
            </div>
          </div>

          {/* Componente Puro de Lista */}
          <div className="pt-4 border-t">
            <VariantsManager 
              variants={variants} 
              parentVariantId={parentVariantId}
              onChange={handleVariantsChange} 
              onEdit={handleEditVariant}
              onSetParent={setParentVariantId}
            />
          </div>

        </div>


        {/* Canais de Vendas */}
        <div className="bg-white p-6 rounded-xl shadow-sm border border-gray-100">
          <h2 className="font-semibold text-lg text-gray-800 border-b pb-2 mb-4">Canais de Venda</h2>
          <div className="space-y-3">
            {marketplaces.length === 0 && <p className="text-sm text-gray-500">Nenhum canal de venda configurado.</p>}
            {marketplaces.map(mp => (
              <label key={mp.id} className="flex items-center gap-3 p-3 border rounded-xl hover:bg-gray-50 cursor-pointer transition-all">
                <input
                  type="checkbox"
                  checked={selectedMarketplaces.includes(mp.id)}
                  onChange={e => {
                    if (e.target.checked) {
                      setSelectedMarketplaces(prev => [...prev, mp.id]);
                    } else {
                      setSelectedMarketplaces(prev => prev.filter(id => id !== mp.id));
                    }
                  }}
                  className="w-5 h-5 text-indigo-600 rounded-lg border-gray-300 focus:ring-indigo-500"
                />
                <div className="w-8 h-8 flex items-center justify-center p-1 bg-white rounded-lg border border-gray-100">
                  <img
                    src={CHANNEL_ICONS[mp.code] || '/logo.png'}
                    alt={mp.name}
                    className="w-full h-full object-contain"
                  />
                </div>
                <span className="text-sm font-semibold text-gray-700">{mp.name}</span>
              </label>
            ))}
          </div>
        </div>

        {/* Action Bar / Rodapé */}
        <div className="fixed bottom-0 left-64 right-0 bg-white border-t p-4 flex justify-end gap-3 z-10 shadow-[0_-4px_6px_-1px_rgba(0,0,0,0.05)]">
          <Button
            type="button"
            onClick={() => navigate('/products')}
            variant="secondary"
            aria-label="Cancelar Operação"
          >
            Cancelar
          </Button>
          <Button
            id="save-product-submit"
            type="submit"
            variant="primary"
            disabled={isSaving}
            onClick={() => {
              if (!variantInput.title && variants.length === 0) {
                addToast('Título é obrigatório para a primeira variante', 'error');
              }
              const hasMainImage = allMedia.some(m => m.isMain) || currentMedia.some(m => m.isMain);
              if (!hasMainImage && variants.length === 0 && currentMedia.length === 0) {
                addToast('Pelo menos uma imagem deve ser marcada como principal', 'error');
              }
            }}
            className="bg-emerald-600 hover:bg-emerald-700 focus:ring-emerald-500 min-w-[160px]"
          >
            {!isSaving && <Save size={20} />}
            {isSaving ? 'Salvando...' : 'Salvar Produto'}
          </Button>
        </div>
      </form >
    </div >
  );
}

