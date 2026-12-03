import React, { useState, useEffect } from 'react';
import { Plus, Edit2, Trash2, CheckCircle2, XCircle, Repeat, Package, Percent, Search, Ticket } from 'lucide-react';
import { subscriptionService } from '../../services/subscriptionService';
import { ProductService } from '../../services/ProductService';
import clsx from 'clsx';
import BaseModal from '../../components/ui/BaseModal';
import Button from '../../components/ui/Button';
import { useToast } from '../../context/ToastContext';
import { getImageUrl } from '../../utils/imageUtils';
import { getProductImages } from '../../utils/productImages';
import { ProductImageLightbox } from '../../components/common/ProductImageLightbox';
import { useProductImageLightbox } from '../../hooks/useProductImageLightbox';

interface SubscriptionProduct {
    productId?: string;
    product?: Partial<Product>;
    quantity: number;
}

interface FrequencyRule {
    frequency: string;
    discountPercentage: number;
}

interface SubscriptionPlan {
    id?: string;
    type: string;
    name: string;
    description: string;
    detailedDescription: string;
    imageUrl: string;
    active: boolean;
    frequencyRules: FrequencyRule[];
    products: SubscriptionProduct[];
    minProducts: number;
    maxProducts: number;
    basePrice: number;
    isCouponPack: boolean;
    couponBundleCount: number;
    couponDiscountPercentage: number;
    couponValidityDays: number;
}

interface Product {
    id: string;
    title?: string;
    name?: string;
    price?: number;
    imageUrl?: string;
    media?: { url: string }[];
}

const INITIAL_PLAN_STATE: SubscriptionPlan = {
    type: 'FIXED',
    name: '',
    description: '',
    detailedDescription: '',
    imageUrl: '',
    active: true,
    frequencyRules: [],
    products: [],
    minProducts: 1,
    maxProducts: 10,
    basePrice: 0,
    isCouponPack: false,
    couponBundleCount: 0,
    couponDiscountPercentage: 0,
    couponValidityDays: 0
};

export function SubscriptionPlansPage() {
    const [plans, setPlans] = useState<SubscriptionPlan[]>([]);
    const [loading, setLoading] = useState(true);
    const [showModal, setShowModal] = useState(false);
    const [editingPlan, setEditingPlan] = useState<SubscriptionPlan>(INITIAL_PLAN_STATE);
    const [availableProducts, setAvailableProducts] = useState<Product[]>([]);
    const lightbox = useProductImageLightbox();
    const [searchTerm, setSearchTerm] = useState('');
    const { addToast } = useToast();
    const [isSaving, setIsSaving] = useState(false);
    const [imageFile, setImageFile] = useState<File | null>(null);
    const [imagePreview, setImagePreview] = useState<string | null>(null);

    useEffect(() => {
        fetchPlans();
        fetchProducts();
    }, []);

    const fetchPlans = async () => {
        try {
            const data = await subscriptionService.getPlans();
            setPlans(data);
        } catch (error) {
            console.error('Erro ao buscar planos:', error);
        } finally {
            setLoading(false);
        }
    };

    const fetchProducts = async () => {
        try {
            const data = await ProductService.getAll({ size: 1000 });
            setAvailableProducts(data.content);
        } catch (error) {
            console.error('Erro ao buscar produtos:', error);
        }
    };
    const handleSave = async (event: React.FormEvent) => {
        if (event) event.preventDefault();
        try {
            setIsSaving(true);
            const planToSave = {
                ...editingPlan,
                isCouponPack: editingPlan.type === 'COUPON',
                // Ensure numeric fields are not NaN
                basePrice: Number(editingPlan.basePrice) || 0,
                couponBundleCount: Number(editingPlan.couponBundleCount) || 0,
                couponDiscountPercentage: Number(editingPlan.couponDiscountPercentage) || 0,
                couponValidityDays: Number(editingPlan.couponValidityDays) || 0
            };

            if (editingPlan.id) {
                await subscriptionService.updatePlan(editingPlan.id, planToSave, imageFile || undefined);
                addToast('Plano atualizado com sucesso!', 'success');
            } else {
                await subscriptionService.createPlan(planToSave, imageFile || undefined);
                addToast('Plano criado com sucesso!', 'success');
            }
            fetchPlans();
            setShowModal(false);
            setEditingPlan(INITIAL_PLAN_STATE);
            setImageFile(null);
            setImagePreview(null);
        } catch (_error: unknown) {
            const errorResponse = _error as { response?: { data?: { detail?: string; message?: string; error?: string } }, message?: string };
            console.error('Erro ao salvar plano:', errorResponse);
            addToast('Erro ao salvar plano: ' + (errorResponse.response?.data?.detail || errorResponse.response?.data?.message || errorResponse.response?.data?.error || errorResponse.message || 'Erro desconhecido'), 'error');
        } finally {
            setIsSaving(false);
        }
    };

    const toggleProduct = (product: Partial<Product> | undefined) => {
        if (!product) return;
        const products = editingPlan.products || [];
        const exists = products.find((_subProduct: SubscriptionProduct) => _subProduct.product?.id === product.id || _subProduct.productId === product.id);
        let newProducts;
        if (exists) {
            newProducts = products.filter((_subProduct: SubscriptionProduct) => (_subProduct.product?.id || _subProduct.productId) !== product.id);
        } else {
            newProducts = [...products, { product, productId: product.id, quantity: 1 }];
        }
        setEditingPlan({ ...editingPlan, products: newProducts });
    };

    const updateProductQuantity = (productId: string, quantity: number) => {
        const newProducts = editingPlan.products.map((_subProduct: SubscriptionProduct) =>
            (_subProduct.product?.id || _subProduct.productId) === productId ? { ..._subProduct, quantity: Number(quantity) } : _subProduct
        );
        setEditingPlan({ ...editingPlan, products: newProducts });
    };

    const toggleFrequency = (freq: string) => {
        const frequencyRules = editingPlan.frequencyRules || [];
        const exists = frequencyRules.find((_ruleItem: FrequencyRule) => _ruleItem.frequency === freq);
        let newRules;
        if (exists) {
            newRules = frequencyRules.filter((_ruleItem: FrequencyRule) => _ruleItem.frequency !== freq);
        } else {
            newRules = [...frequencyRules, { frequency: freq, discountPercentage: 0 }];
        }
        setEditingPlan({ ...editingPlan, frequencyRules: newRules });
    };

    const updateDiscount = (freq: string, discount: string | number) => {
        const newRules = editingPlan.frequencyRules.map((_ruleItem: FrequencyRule) =>
            _ruleItem.frequency === freq ? { ..._ruleItem, discountPercentage: discount === '' ? 0 : Number(discount) } : _ruleItem
        );
        setEditingPlan({ ...editingPlan, frequencyRules: newRules });
    };

    const filteredProducts = availableProducts.filter(_productItem => {
        const isNotSelected = !(editingPlan?.products || []).some((_subProduct: SubscriptionProduct) => (_subProduct.product?.id || _subProduct.productId) === _productItem.id);
        const productName = _productItem.title || _productItem.name || '';
        const matchesSearch = productName.toLowerCase().includes(searchTerm.toLowerCase());
        return isNotSelected && matchesSearch;
    }).slice(0, 15);

    if (loading) return (
        <div className="flex flex-col items-center justify-center p-20 space-y-4">
            <div className="animate-spin rounded-full h-12 w-12 border-b-2 border-indigo-600"></div>
            <p className="text-gray-500 font-medium">Sincronizando planos...</p>
        </div>
    );

    return (
        <div className="space-y-6">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <h1 className="text-2xl font-bold text-gray-900">Assinaturas (Ateliê+)</h1>
                    <p className="text-gray-500">Gerencie seus planos de recorrência e combos exclusivos.</p>
                </div>
                <button
                    onClick={() => {
                        setEditingPlan(INITIAL_PLAN_STATE);
                        setShowModal(true);
                    }}
                    className="flex w-full items-center justify-center gap-2 bg-indigo-600 text-white px-4 py-2 rounded-lg hover:bg-indigo-700 transition sm:w-auto"
                >
                    <Plus size={20} />
                    Novo Plano
                </button>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
                {plans.map(plan => (
                    <div key={plan.id} className="bg-white rounded-xl shadow-sm border border-gray-200 overflow-hidden hover:shadow-md transition">
                        <div className="p-6">
                            <div className="flex justify-between items-start mb-4">
                                <div className={clsx(
                                    "px-2 py-1 rounded text-xs font-bold uppercase tracking-wider",
                                    plan.isCouponPack ? "bg-amber-100 text-amber-700" :
                                        plan.type === 'FIXED' ? "bg-blue-100 text-blue-700" : "bg-purple-100 text-purple-700"
                                )}>
                                    {plan.isCouponPack ? 'Venda de Cupons' : plan.type === 'FIXED' ? 'Fixo (Admin)' : 'Customizado'}
                                </div>
                                {plan.active ? <CheckCircle2 className="text-green-500" size={18} /> : <XCircle className="text-red-500" size={18} />}
                            </div>
                            <h3 className="text-lg font-bold text-gray-900 mb-1">{plan.name}</h3>
                            <p className="text-gray-500 text-sm mb-4 line-clamp-2">{plan.description}</p>

                            <div className="space-y-2 mb-6 text-sm text-gray-600">
                                <div className="flex items-center gap-2">
                                    <Repeat size={16} />
                                    <span>{plan.frequencyRules?.length || 0} frequências configuradas</span>
                                </div>
                                <div className="flex items-center gap-2">
                                    {plan.isCouponPack ? <Ticket size={16} /> : <Package size={16} />}
                                    <span>
                                        {plan.isCouponPack
                                            ? `${plan.couponBundleCount || 0} cupons de ${plan.couponDiscountPercentage || 0}%`
                                            : plan.type === 'FIXED' ? `${plan.products?.length || 0} produtos inclusos` : `${plan.minProducts || 1}-${plan.maxProducts || 10} itens p/ kit`
                                        }
                                    </span>
                                </div>
                                <div className="flex items-center gap-2 font-bold text-indigo-600">
                                    <Percent size={16} className="text-gray-400" />
                                    <span>A partir de R$ {plan.basePrice?.toFixed(2) || '0.00'}</span>
                                </div>
                            </div>

                            <div className="flex gap-2">
                                <Button
                                    onClick={() => {
                                        setEditingPlan({
                                            ...INITIAL_PLAN_STATE,
                                            ...plan,
                                            // Ensure nested arrays are cloned
                                            frequencyRules: plan.frequencyRules ? [...plan.frequencyRules] : [],
                                            products: plan.products ? [...plan.products] : []
                                        });
                                        setImagePreview(plan.imageUrl ? getImageUrl(plan.imageUrl || '') : null);
                                        setShowModal(true);
                                    }}
                                    variant="secondary"
                                    className="flex-1 py-1"
                                >
                                    <Edit2 size={16} />
                                    Editar
                                </Button>
                                <Button
                                    onClick={async () => {
                            if (confirm('Excluir plano?') && plan.id) {
                                await subscriptionService.deletePlan(plan.id);
                                addToast('Plano excluído.', 'success');
                                fetchPlans();
                            }
                                    }}
                                    variant="secondary"
                                    className="text-red-600 hover:text-red-700 hover:bg-red-50"
                                >
                                    <Trash2 size={18} />
                                </Button>
                            </div>
                        </div>
                    </div>
                ))}

                {plans.length === 0 && !loading && (
                    <div className="col-span-full py-12 text-center bg-white rounded-xl border border-dashed border-gray-300">
                        <Repeat size={48} className="mx-auto text-gray-300 mb-4" />
                        <h3 className="text-lg font-medium text-gray-900">Nenhum plano criado</h3>
                        <p className="text-gray-500">Comece criando um plano fixo ou de cupons para seus clientes.</p>
                    </div>
                )}
            </div>

            <BaseModal
                isOpen={showModal}
                onClose={() => setShowModal(false)}
                title="Configurar Plano de Assinatura"
                maxWidth="max-w-2xl"
            >
                <form onSubmit={handleSave} className="space-y-6">
                    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                        <div className="space-y-1">
                            <label className="text-xs font-bold text-gray-500 uppercase">Tipo</label>
                            <select
                                value={editingPlan.type || 'FIXED'}
                                onChange={(event) => setEditingPlan({ ...editingPlan, type: event.target.value, isCouponPack: event.target.value === 'COUPON' })}
                                className="w-full border rounded-lg p-2 focus:ring-2 focus:ring-indigo-500 focus:border-indigo-500 outline-none"
                            >
                                <option value="FIXED">Fixo (Admin escolhe)</option>
                                <option value="COUPON">Pacote de Cupons (Venda)</option>
                            </select>
                        </div>
                        <div className="space-y-1">
                            <label className="text-xs font-bold text-gray-500 uppercase">Nome</label>
                            <input
                                type="text"
                                value={editingPlan.name || ''}
                                required
                                onChange={(event) => setEditingPlan({ ...editingPlan, name: event.target.value })}
                                className="w-full border rounded-lg p-2 outline-none focus:ring-2 focus:ring-indigo-500"
                                placeholder="Ex: Combo Axé Mensal"
                            />
                        </div>
                    </div>

                    <div className="grid grid-cols-1 gap-4">
                        <div className="space-y-1">
                            <label className="text-xs font-bold text-gray-500 uppercase">Valor (Preço Base)</label>
                            <div className="relative">
                                <span className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 text-sm">R$</span>
                                <input
                                    type="number"
                                    step="0.01"
                                    value={editingPlan.basePrice || ''}
                                    onChange={(event) => setEditingPlan({ ...editingPlan, basePrice: event.target.value === '' ? 0 : parseFloat(event.target.value) })}
                                    className="w-full border rounded-lg p-2 pl-9 outline-none focus:ring-2 focus:ring-indigo-500"
                                    placeholder="0.00"
                                />
                            </div>
                        </div>
                    </div>

                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase">Resumo (Descrição Curta)</label>
                        <textarea
                            value={editingPlan.description || ''}
                            onChange={(event) => setEditingPlan({ ...editingPlan, description: event.target.value })}
                            className="w-full border rounded-lg p-2 outline-none focus:ring-2 focus:ring-indigo-500 min-h-[60px]"
                            placeholder="Breve resumo para o card do plano..."
                        />
                    </div>

                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase">Descrição Detalhada</label>
                        <textarea
                            value={editingPlan.detailedDescription || ''}
                            onChange={(event) => setEditingPlan({ ...editingPlan, detailedDescription: event.target.value })}
                            className="w-full border rounded-lg p-2 outline-none focus:ring-2 focus:ring-indigo-500 min-h-[120px]"
                            placeholder="Descreva todos os detalhes, benefícios e o que está incluído no plano..."
                        />
                    </div>

                    <div className="space-y-1">
                        <label className="text-xs font-bold text-gray-500 uppercase">Imagem de Capa</label>
                        <div className="flex items-center gap-4">
                            <div className="relative flex-1">
                                <input
                                    type="file"
                                    accept="image/*"
                                    onChange={(event) => {
                                        const file = event.target.files?.[0];
                                        if (file) {
                                            setImageFile(file);
                                            setImagePreview(URL.createObjectURL(file));
                                        }
                                    }}
                                    className="hidden"
                                    id="plan-image-upload"
                                />
                                <label
                                    htmlFor="plan-image-upload"
                                    className="flex items-center justify-center gap-2 w-full border-2 border-dashed border-gray-200 rounded-lg p-4 cursor-pointer hover:border-indigo-400 hover:bg-indigo-50 transition"
                                >
                                    <Package className="text-gray-400" size={20} />
                                    <span className="text-sm text-gray-500 font-medium">
                                        {imageFile ? imageFile.name : 'Selecionar imagem...'}
                                    </span>
                                </label>
                            </div>
                            {(imagePreview || editingPlan.imageUrl) && (
                                <div className="h-16 w-16 rounded-lg overflow-hidden border bg-gray-50">
                                    <img
                                        src={imagePreview || getImageUrl(editingPlan.imageUrl)}
                                        alt="Preview"
                                        className="w-full h-full object-cover"
                                    />
                                </div>
                            )}
                        </div>
                        <p className="text-[10px] text-gray-400 italic mt-1">* Se não selecionar uma nova imagem, a atual será mantida.</p>
                    </div>

                    {editingPlan.type === 'COUPON' ? (
                        <div className="bg-amber-50 rounded-xl p-4 border border-amber-100 space-y-4">
                            <div className="flex items-center gap-2 text-amber-700 font-bold text-sm">
                                <Ticket size={18} /> Configuração do Pacote de Cupons
                            </div>
                            <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
                                <div className="space-y-1">
                                    <label className="text-[10px] font-bold text-amber-600 uppercase">Qtd. Cupons</label>
                                    <input
                                        type="number"
                                        value={editingPlan.couponBundleCount || ''}
                                        onChange={(event) => setEditingPlan({ ...editingPlan, couponBundleCount: event.target.value === '' ? 0 : parseInt(event.target.value) })}
                                        className="w-full p-2 border border-amber-200 rounded-lg outline-none focus:ring-2 focus:ring-amber-500 text-center"
                                        placeholder="0"
                                    />
                                </div>
                                <div className="space-y-1">
                                    <label className="text-[10px] font-bold text-amber-600 uppercase">% Desconto</label>
                                    <input
                                        type="number"
                                        value={editingPlan.couponDiscountPercentage || ''}
                                        onChange={(event) => setEditingPlan({ ...editingPlan, couponDiscountPercentage: event.target.value === '' ? 0 : parseFloat(event.target.value) })}
                                        className="w-full p-2 border border-amber-200 rounded-lg outline-none focus:ring-2 focus:ring-amber-500 text-center"
                                        placeholder="0"
                                    />
                                </div>
                                <div className="space-y-1">
                                    <label className="text-[10px] font-bold text-amber-600 uppercase">Validade (Dias)</label>
                                    <input
                                        type="number"
                                        value={editingPlan.couponValidityDays || ''}
                                        onChange={(event) => setEditingPlan({ ...editingPlan, couponValidityDays: event.target.value === '' ? 0 : parseInt(event.target.value) })}
                                        className="w-full p-2 border border-amber-200 rounded-lg outline-none focus:ring-2 focus:ring-amber-500 text-center"
                                        placeholder="0"
                                    />
                                </div>
                            </div>
                            <p className="text-[10px] text-amber-600 italic">* O cliente receberá {editingPlan.couponBundleCount || 0} cupons de {editingPlan.couponDiscountPercentage || 0}% válidos por {editingPlan.couponValidityDays || 0} dias após cada ciclo de pagamento.</p>
                        </div>
                    ) : (
                        <div className="space-y-4">
                            <div className="flex justify-between items-center">
                                <label className="text-xs font-bold text-gray-500 uppercase">Produtos Selecionados</label>
                                <span className="text-xs text-indigo-600 border border-indigo-100 bg-indigo-50 px-2 py-0.5 rounded-full">Soma do Admin</span>
                            </div>

                            <div className="space-y-2 max-h-[200px] overflow-y-auto pr-1 custom-scrollbar border rounded-xl p-2 bg-gray-50/50">
                                {(editingPlan.products || []).map((_subProduct: SubscriptionProduct) => (
                                    <div key={_subProduct.product?.id || _subProduct.productId} className="flex items-center justify-between p-2 bg-white rounded-lg border border-gray-100 shadow-sm">
                                        <div className="flex items-center gap-3 min-w-0">
                                            <button type="button" onClick={() => lightbox.open(getProductImages(_subProduct.product), _subProduct.product?.title || _subProduct.product?.name || 'Produto')} aria-label="Visualizar imagem do produto" className="block focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 rounded">
                                              <img src={getImageUrl(_subProduct.product?.media?.[0]?.url || _subProduct.product?.imageUrl || '')} alt="" className="w-10 h-10 rounded object-cover border bg-white flex-shrink-0" />
                                            </button>
                                            <div className="min-w-0">
                                                <p className="text-sm font-medium text-gray-900 truncate">{_subProduct.product?.title || _subProduct.product?.name}</p>
                                                <p className="text-xs text-gray-500">R$ {_subProduct.product?.price?.toFixed(2)}</p>
                                            </div>
                                        </div>
                                        <div className="flex items-center gap-2 flex-shrink-0">
                                            <input
                                                type="number"
                                                min="1"
                                                value={_subProduct.quantity || 1}
                                                onChange={(event) => updateProductQuantity(_subProduct.product?.id || _subProduct.productId || '', Number(event.target.value))}
                                                className="w-12 border rounded p-1 text-center text-sm outline-none focus:ring-1 focus:ring-indigo-500"
                                            />
                                            <button type="button" onClick={() => toggleProduct(_subProduct.product)} className="text-red-500 hover:bg-red-50 p-1 rounded transition">
                                                <Plus size={16} className="rotate-45" />
                                            </button>
                                        </div>
                                    </div>
                                ))}
                                {(editingPlan.products || []).length === 0 && (
                                    <div className="text-center py-6 text-gray-400 text-xs border-2 border-dashed rounded-lg bg-white/50">
                                        Nenhum produto adicionado. Escolha na lista abaixo.
                                    </div>
                                )}
                            </div>

                            <div className="space-y-2">
                                <div className="flex items-center justify-between">
                                    <label className="text-xs font-bold text-gray-500 uppercase">Escolher Produtos</label>
                                    <div className="relative">
                                        <Search size={14} className="absolute left-2 top-1/2 -translate-y-1/2 text-gray-400" />
                                        <input
                                            type="text"
                                            placeholder="Buscar produto..."
                                            value={searchTerm}
                                            onChange={(event) => setSearchTerm(event.target.value)}
                                            className="pl-8 pr-2 py-1 text-xs border rounded-lg outline-none focus:ring-1 focus:ring-indigo-500 w-32 md:w-48"
                                        />
                                    </div>
                                </div>
                                <div className="grid grid-cols-1 gap-1 min-h-[140px] max-h-[180px] overflow-y-auto border rounded-xl p-2 bg-white shadow-inner custom-scrollbar">
                                    {filteredProducts.map(product => (
                                        <button
                                            key={product.id}
                                            type="button"
                                            onClick={() => {
                                                toggleProduct(product);
                                                setSearchTerm('');
                                            }}
                                            className="flex items-center gap-3 p-2 hover:bg-indigo-50 rounded-lg text-left transition text-sm group"
                                        >
                                            <button type="button" onClick={() => lightbox.open(getProductImages(product), product.title || product.name || 'Produto')} aria-label="Visualizar imagem do produto" className="block focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 rounded">
                                              <img src={getImageUrl(product.media?.[0]?.url || product.imageUrl || '')} alt="" className="w-8 h-8 rounded object-cover flex-shrink-0" />
                                            </button>
                                            <span className="flex-1 truncate font-medium text-gray-700 group-hover:text-indigo-600">{product.title || product.name}</span>
                                            <Plus size={14} className="text-indigo-400 group-hover:scale-110 transition" />
                                        </button>
                                    ))}
                                    {searchTerm.length > 0 && filteredProducts.length === 0 && (
                                        <p className="text-center py-2 text-xs text-gray-400">Nenhum produto encontrado.</p>
                                    )}
                                </div>
                            </div>
                        </div>
                    )}

                    <div className="space-y-4">
                        <label className="text-xs font-bold text-gray-500 uppercase flex items-center gap-1">
                            <Percent size={14} /> Frequências e Descontos
                        </label>
                        <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                            {[
                                { key: 'WEEKLY', label: 'Semanal' },
                                { key: 'BIWEEKLY', label: 'Quinzenal' },
                                { key: 'MONTHLY', label: 'Mensal' }
                            ].map(freq => {
                                const frequencyRules = editingPlan.frequencyRules || [];
                                const rule = frequencyRules.find((_ruleItem: FrequencyRule) => _ruleItem.frequency === freq.key);
                                return (
                                    <div key={freq.key} className="flex flex-col gap-1">
                                        <button
                                            type="button"
                                            onClick={() => toggleFrequency(freq.key)}
                                            className={clsx(
                                                "text-[10px] text-left uppercase px-2 py-0.5 rounded-t font-bold transition",
                                                rule ? "bg-indigo-600 text-white" : "bg-gray-100 text-gray-400"
                                            )}
                                        >
                                            {freq.label}
                                        </button>
                                        <div className={clsx(
                                            "flex items-center border rounded-b overflow-hidden transition",
                                            rule ? "border-indigo-600 ring-1 ring-indigo-600" : "border-gray-100 opacity-50 pointer-events-none"
                                        )}>
                                            <input
                                                type="number"
                                                value={rule ? (rule.discountPercentage || '') : ''}
                                                onChange={(event) => updateDiscount(freq.key, event.target.value)}
                                                placeholder="0"
                                                className="w-full p-2 text-sm outline-none text-center"
                                            />
                                            <span className="bg-gray-50 px-2 py-2 text-xs text-gray-400 font-bold">%</span>
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    </div>

                    <div className="flex gap-3 pt-4 border-t">
                        <Button type="button" onClick={() => setShowModal(false)} variant="secondary" className="flex-1">Cancelar</Button>
                        <Button type="submit" isLoading={isSaving} variant="primary" className="flex-1 shadow-lg shadow-indigo-100">Salvar Plano</Button>
                    </div>
                </form>
            </BaseModal>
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
