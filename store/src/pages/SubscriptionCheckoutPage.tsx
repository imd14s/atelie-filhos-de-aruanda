import React, { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { ChevronLeft, Package, Clock, ShieldCheck, CheckCircle, Search, Plus, Trash2, Loader2, MapPin } from 'lucide-react';
import SEO from '../components/SEO';
import { frequencyLabel, frequencyPeriodLabel } from '../utils/subscriptionLabels';
import subscriptionService, { SubscriptionPriceBreakdown } from '../services/subscriptionService';
import { productService } from '../services/productService';
import addressService from '../services/addressService';
import { SubscriptionPlan, Address, Product, User } from '../types';
import { useToast } from '../context/ToastContext';

interface SelectionProduct {
    id: string;
    name: string;
    price: number;
    quantity: number;
}

const SubscriptionCheckoutPage: React.FC = () => {
    const { id } = useParams<{ id: string }>();
    const navigate = useNavigate();
    const userStr = localStorage.getItem('user');
    const user: User | null = userStr ? JSON.parse(userStr) : null;

    const [plan, setPlan] = useState<SubscriptionPlan | null>(null);
    const [loading, setLoading] = useState<boolean>(true);
    const [submitting, setSubmitting] = useState<boolean>(false);
    const [success, setSuccess] = useState<boolean>(false);

    // Form State
    const [selectedFrequency, setSelectedFrequency] = useState<string>('');
    const [selectedProducts, setSelectedProducts] = useState<SelectionProduct[]>([]);
    const [selectedAddress, setSelectedAddress] = useState<Address | null>(null);
    const [userAddresses, setUserAddresses] = useState<Address[]>([]);
    const { addToast } = useToast();

    // Product Search State (for CUSTOM kit)
    const [searchTerm, setSearchTerm] = useState<string>('');
    const [searchResults, setSearchResults] = useState<Product[]>([]);
    const [searching, setSearching] = useState<boolean>(false);
  const [priceBreakdown, setPriceBreakdown] = useState<SubscriptionPriceBreakdown | null>(null);

    useEffect(() => {
        if (!user) {
            addToast('Faça login para assinar um plano.', 'error');
            navigate('/assinaturas');
            return;
        }

        const loadData = async () => {
            if (!id) return;
            try {
                const planData = await subscriptionService.getPlan(id);
                setPlan(planData);

                const params = new URLSearchParams(window.location.search);
                const freqParam = params.get('frequency');

                // Set frequency: query param > first available
                if (freqParam && planData.frequencyRules?.some((rule) => rule.frequency === freqParam)) {
                    setSelectedFrequency(freqParam);
                } else if (planData.frequencyRules?.[0]) {
                    setSelectedFrequency(planData.frequencyRules[0].frequency);
                }

                // If FIXED plan, pre-fill products
                if (planData.type === 'FIXED' && planData.products) {
                    interface PlanProduct {
                        product: { id?: string; name: string; price?: number };
                        quantity: number;
                    }
 setSelectedProducts(planData.products.map((planProduct: PlanProduct) => ({
 id: planProduct.product.id || '',
 name: planProduct.product.name,
 price: planProduct.product.price || 0,
 quantity: planProduct.quantity
 })));
                }

                // Load addresses
                const addresses = await addressService.list();
                setUserAddresses(addresses);
 const defaultAddress = addresses.find((addr) => addr.isDefault) || addresses[0];
 if (defaultAddress) setSelectedAddress(defaultAddress);

 } catch (loadError) {
 console.error(loadError);
 } finally {
                setLoading(false);
            }
        };
        loadData();
    }, [id, navigate, user, addToast]);

    useEffect(() => {
        if (searchTerm.length > 2) {
            setSearching(true);
            const timer = setTimeout(async () => {
                try {
                    const response = await productService.getProducts({ search: searchTerm });
                    setSearchResults(response.content.slice(0, 5));
                } finally {
                    setSearching(false);
                }
            }, 500);
            return () => clearTimeout(timer);
        } else {
            setSearchResults([]);
        }
    }, [searchTerm]);

    const handleAddProduct = (product: Product) => {
        if (!plan || (plan.maxProducts && selectedProducts.length >= plan.maxProducts)) {
            addToast(`Limite máximo de ${plan?.maxProducts} produtos atingido.`, 'error');
            return;
        }
        setSelectedProducts(prev => {
            const existing = prev.find(product => product.id === product.id);
            if (existing) {
                return prev.map(product => product.id === product.id ? { ...product, quantity: product.quantity + 1 } : product);
            }
            return [...prev, { id: product.id, name: product.name, price: product.price, quantity: 1 }];
        });
        setSearchTerm('');
    };

    const handleRemoveProduct = (productId: string) => {
        setSelectedProducts(prev => prev.filter(product => product.id !== productId));
    };

  const fetchPriceBreakdown = useCallback(async () => {
    if (!plan || !selectedFrequency) return;
    try {
      const breakdown = await subscriptionService.calculatePrice(plan.id, {
        frequency: selectedFrequency,
        selectedProducts: selectedProducts.map((selProd) => ({ productId: selProd.id, quantity: selProd.quantity })),
        cep: selectedAddress?.zipCode || undefined,
        includeShippingInTotal: true,
      });
      setPriceBreakdown(breakdown);
    } catch {
      setPriceBreakdown(null);
    }
  }, [plan, selectedFrequency, selectedProducts, selectedAddress]);

  useEffect(() => {
    fetchPriceBreakdown();
  }, [fetchPriceBreakdown]);

  const calculateTotal = () => {
    if (priceBreakdown) return priceBreakdown.finalPrice;
    if (!plan) return 0;
    const productsTotal = selectedProducts.reduce((accumulated, product) => accumulated + (product.price * product.quantity), 0);
    return (plan.basePrice || 0) + productsTotal;
  };

    const handleSubmit = async () => {
        if (!plan || !user) return;

        if (plan.type === 'CUSTOM' && plan.minProducts && selectedProducts.length < plan.minProducts) {
            addToast(`Selecione pelo menos ${plan.minProducts} produtos.`, 'error');
            return;
        }
        if (!selectedAddress) {
            addToast('Selecione um endereço de entrega.', 'error');
            return;
        }

        setSubmitting(true);
        try {
            await subscriptionService.subscribe({
                planId: plan.id,
                frequency: selectedFrequency,
                shippingAddressId: selectedAddress.id,
                items: selectedProducts.map((subProduct) => ({ productId: subProduct.id, quantity: subProduct.quantity }))
            });
            setSuccess(true);
 } catch (submitError) {
 console.error(submitError);
 addToast('Erro ao processar assinatura. Tente novamente.', 'error');
        } finally {
            setSubmitting(false);
        }
    };

    if (loading) return (
        <div className="min-h-screen flex items-center justify-center">
            <Loader2 className="animate-spin text-[var(--azul-profundo)]" size={40} />
        </div>
    );

    if (success && plan) return (
        <div className="min-h-screen bg-[var(--branco-off-white)] flex flex-col items-center justify-center p-4 text-center">
            <SEO title="Assinatura Confirmada" noIndex={true} />
            <div className="w-20 h-20 bg-green-100 rounded-full flex items-center justify-center text-green-600 mb-8">
                <CheckCircle size={40} />
            </div>
            <h1 className="font-playfair text-4xl text-[var(--azul-profundo)] mb-4">Assinatura Ativada!</h1>
            <p className="font-lato text-base text-[var(--azul-profundo)]/60 mb-8 max-w-md">
                Parabéns! Sua assinatura do plano <strong>{plan.name}</strong> foi confirmada.
                Você receberá seus produtos em casa a cada {frequencyPeriodLabel(selectedFrequency)}.
            </p>
            <Link to="/perfil/assinaturas" className="bg-[var(--azul-profundo)] text-white px-10 py-4 font-lato text-xs uppercase tracking-widest hover:bg-[#0a1e33] transition-all">
                Gerenciar minhas assinaturas
            </Link>
        </div>
    );

    if (!plan) return null;

    return (
        <div className="bg-[var(--branco-off-white)] min-h-screen pb-24">
            <SEO title={`Assinar ${plan.name}`} noIndex={true} />
            <div className="max-w-7xl mx-auto px-4 pt-12">
                <Link to="/assinaturas" className="inline-flex items-center gap-2 text-[var(--azul-profundo)]/40 hover:text-[var(--azul-profundo)] mb-12">
                    <ChevronLeft size={16} />
                    <span className="font-lato text-[10px] uppercase tracking-widest">Voltar para planos</span>
                </Link>

                <div className="flex flex-col lg:flex-row gap-12">
                    {/* Configuração */}
                    <div className="flex-[1.5] space-y-12">
                        <section>
                            <h1 className="font-playfair text-3xl text-[var(--azul-profundo)] mb-2">Finalizar Assinatura</h1>
                            <p className="text-gray-500">Configuração do seu plano {plan.name}</p>
                        </section>

                        {/* 1. Produtos */}
                        <section className="bg-white p-8 border border-gray-100 rounded-xl shadow-sm">
                            <h2 className="font-playfair text-xl text-[var(--azul-profundo)] mb-6 flex items-center gap-3">
                                <Package className="text-[var(--dourado-suave)]" />
                                {plan.type === 'FIXED' ? 'Produtos Inclusos' : 'Monte seu Kit'}
                            </h2>

                            {plan.type === 'CUSTOM' && (
                                <div className="mb-6">
                                    <div className="relative">
                                        <Search className="absolute left-4 top-1/2 -translate-y-1/2 text-gray-400" size={18} />
                                        <input
                                            type="text"
                                            placeholder="Busque produtos para seu kit..."
                                            value={searchTerm}
                                            onChange={(event) => setSearchTerm(event.target.value)}
                                            className="w-full pl-12 pr-4 py-3 bg-gray-50 border border-gray-200 rounded-lg text-sm outline-none focus:border-[var(--dourado-suave)] transition"
                                        />
                                        {searching && <Loader2 className="absolute right-4 top-1/2 -translate-y-1/2 animate-spin text-gray-400" size={18} />}
                                    </div>
                                    {searchResults.length > 0 && (
                                        <div className="mt-2 bg-white border border-gray-100 rounded-lg shadow-xl overflow-hidden animate-in fade-in slide-in-from-top-2">
                                            {searchResults.map(product => (
                                                <button key={product.id} onClick={() => handleAddProduct(product)} className="w-full px-4 py-3 flex items-center justify-between hover:bg-gray-50 text-left border-b border-gray-50 last:border-0">
                                                    <span className="text-sm font-medium">{product.name}</span>
                                                    <Plus size={16} className="text-[var(--dourado-suave)]" />
                                                </button>
                                            ))}
                                        </div>
                                    )}
                                    <p className="mt-2 text-[10px] uppercase tracking-wider text-gray-400">
                                        Selecione de {plan.minProducts} a {plan.maxProducts} itens
                                    </p>
                                </div>
                            )}

                            <div className="space-y-4">
 {selectedProducts.map((selProduct) => (
 <div key={selProduct.id} className="flex items-center justify-between p-4 bg-gray-50 rounded-lg border border-gray-100 transition hover:border-[var(--dourado-suave)]/30">
 <div className="flex items-center gap-4">
 <div className="w-10 h-10 bg-white border border-gray-100 rounded flex items-center justify-center"><Package size={20} className="text-gray-300" /></div>
 <div>
 <p className="text-sm font-bold text-[var(--azul-profundo)]">{selProduct.name}</p>
 <p className="text-xs text-gray-500">{selProduct.quantity} un. • {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(selProduct.price)}</p>
 </div>
 </div>
 {plan.type === 'CUSTOM' && (
 <button onClick={() => handleRemoveProduct(selProduct.id)} className="text-gray-300 hover:text-red-500 p-2"><Trash2 size={18} /></button>
 )}
                                    </div>
                                ))}
                                {selectedProducts.length === 0 && (
                                    <div className="text-center py-8 text-gray-400 border-2 border-dashed border-gray-100 rounded-xl">Nenhum produto selecionado</div>
                                )}
                            </div>
                        </section>

                        {/* 2. Frequência */}
                        <section className="bg-white p-8 border border-gray-100 rounded-xl shadow-sm">
                            <h2 className="font-playfair text-xl text-[var(--azul-profundo)] mb-6 flex items-center gap-3">
                                <Clock className="text-[var(--dourado-suave)]" /> Frequência de Entrega
                            </h2>
                            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
                                {plan.frequencyRules?.map(rule => (
                                    <button
                                        key={rule.frequency}
                                        onClick={() => setSelectedFrequency(rule.frequency)}
                                        className={`p-4 rounded-xl border-2 transition-all text-left group ${selectedFrequency === rule.frequency ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-gray-50 hover:border-gray-200'}`}
                                    >
                                        <p className={`text-sm font-bold ${selectedFrequency === rule.frequency ? 'text-[var(--azul-profundo)]' : 'text-gray-400'}`}>
                                            {frequencyLabel(rule.frequency)}
                                        </p>
                                        {rule.discountPercentage > 0 && (
                                            <p className="text-xs text-green-600 mt-1">-{rule.discountPercentage}% de desconto</p>
                                        )}
                                    </button>
                                ))}
                            </div>
                        </section>

                        {/* 3. Endereço */}
                        <section className="bg-white p-8 border border-gray-100 rounded-xl shadow-sm">
                            <h2 className="font-playfair text-xl text-[var(--azul-profundo)] mb-6 flex items-center gap-3">
                                <MapPin className="text-[var(--dourado-suave)]" /> Endereço de Entrega
                            </h2>
                            <div className="space-y-4">
                                {userAddresses.map((userAddr) => (
                                    <button
 key={userAddr.id}
 onClick={() => setSelectedAddress(userAddr)}
 className={`w-full p-4 rounded-xl border-2 transition-all text-left flex items-center justify-between ${selectedAddress?.id === userAddr.id ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-gray-50 hover:border-gray-200'}`}
 >
 <div>
 <p className="text-sm font-bold text-[var(--azul-profundo)]">{userAddr.label || 'Endereço'} {userAddr.isDefault && <span className="text-[9px] bg-blue-100 text-blue-700 px-1.5 py-0.5 rounded font-bold uppercase ml-2">Padrão</span>}</p>
 <p className="text-xs text-gray-500 mt-0.5">{userAddr.street}, {userAddr.number} - {userAddr.city}</p>
 </div>
 {selectedAddress?.id === userAddr.id && <CheckCircle size={18} className="text-[var(--dourado-suave)]" />}
                                    </button>
                                ))}
                                <Link to="/perfil/enderecos" className="inline-block text-xs text-[var(--dourado-suave)] font-bold uppercase tracking-wider hover:opacity-80 transition">+ Gerenciar Endereços</Link>
                            </div>
                        </section>
                    </div>

                    {/* Resumo */}
                    <div className="flex-1 lg:sticky lg:top-32 h-fit">
                        <div className="bg-white p-8 border border-gray-100 rounded-xl shadow-lg space-y-8">
                            <h2 className="font-playfair text-2xl text-[var(--azul-profundo)]">Resumo da Assinatura</h2>
        <div className="space-y-4 border-t border-gray-50 pt-6">
                <div className="flex justify-between text-sm text-gray-600">
                  <span>Base do Plano</span>
                  <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(priceBreakdown?.basePrice ?? plan.basePrice ?? 0)}</span>
                </div>
                <div className="flex justify-between text-sm text-gray-600">
                  <span>Produtos ({selectedProducts.length})</span>
                  <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(priceBreakdown?.productsPrice ?? selectedProducts.reduce((accumulated, product) => accumulated + (product.price * product.quantity), 0))}</span>
                </div>
                {priceBreakdown && priceBreakdown.frequencyDiscountAmount > 0 && (
                  <div className="flex justify-between text-sm text-green-600">
                    <span>Desconto ({priceBreakdown.frequencyDiscountPercentage}%)</span>
                    <span>-{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(priceBreakdown.frequencyDiscountAmount)}</span>
                  </div>
                )}
                {priceBreakdown && priceBreakdown.shippingCost > 0 && (
                  <div className="flex justify-between text-sm text-gray-600">
                    <span>Frete</span>
                    <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(priceBreakdown.shippingCost)}</span>
                  </div>
                )}
                <div className="flex justify-between text-xl font-bold text-[var(--azul-profundo)] pt-4 border-t border-gray-50">
                  <span>Total Recorrente</span>
                  <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(calculateTotal())}</span>
                </div>
                                <p className="text-[10px] text-gray-400 leading-relaxed text-center italic">Este valor será cobrado automaticamente a cada {frequencyPeriodLabel(selectedFrequency)}.</p>
                            </div>

                            <div className="pt-4 space-y-4">
                                <div className="bg-gray-50 p-4 rounded-lg flex items-start gap-3">
                                    <ShieldCheck className="text-green-600 shrink-0" size={20} />
                                    <p className="text-[10px] text-gray-500 leading-relaxed">
                                        Pagamento processado via Mercado Pago. O valor será debitado no cartão cadastrado em sua conta. Você pode cancelar ou pausar a qualquer momento.
                                    </p>
                                </div>
                                <button
                                    onClick={handleSubmit}
                                    disabled={submitting}
                                    className="w-full bg-[var(--azul-profundo)] text-white py-5 rounded-xl font-bold uppercase tracking-widest hover:bg-[#0a1e33] transition-all flex items-center justify-center gap-3 shadow-xl shadow-blue-900/10 disabled:opacity-50"
                                >
                                    {submitting ? <Loader2 className="animate-spin" size={20} /> : 'Confirmar Assinatura'}
                                </button>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
};

export default SubscriptionCheckoutPage;
