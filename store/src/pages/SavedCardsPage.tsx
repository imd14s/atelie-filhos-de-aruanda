import React, { useState, useEffect, useRef, useCallback } from 'react';
import { CreditCard, Plus, Trash2, ShieldCheck, AlertTriangle, Loader2, AlertCircle } from 'lucide-react';
import SEO from '../components/SEO';
import { useOutletContext } from 'react-router-dom';
import cardService from '../services/cardService';
import { useMercadoPago } from '../hooks/useMercadoPago';
import { User, Card } from '../types';
import type { CardFormInstance } from '../types/mercadopago';
import { translateMPError, mapCardFormErrors } from '../utils/paymentUtils';
import { useToast } from '../context/ToastContext';

interface UserContext {
    user: User | null;
}

const brandLogos: Record<string, string> = {
    visa: '💳 Visa',
    master: '💳 Mastercard',
    amex: '💳 Amex',
    elo: '💳 Elo',
    hipercard: '💳 Hipercard',
};

const SavedCardsPage: React.FC = () => {
    const { user } = useOutletContext<UserContext>();
    const { mpInstance, loading: mpLoading, isConfigured } = useMercadoPago();
    const [cards, setCards] = useState<Card[]>([]);
    const [loading, setLoading] = useState<boolean>(true);
    const [showAddForm, setShowAddForm] = useState<boolean>(false);
    const [saving, setSaving] = useState<boolean>(false);
    const { addToast } = useToast();
    const cardFormRef = useRef<CardFormInstance | null>(null);
    // Mantém o callback mais recente em ref para os callbacks do cardForm
    // sem depender de addToast nas deps do mount — evita reset do iframe
    // a cada re-render do ToastProvider em mid-input.
    const addToastRef = useRef(addToast);
    useEffect(() => { addToastRef.current = addToast; }, [addToast]);

    useEffect(() => {
        const userId = user?.id || user?.googleId;
        if (userId) {
            fetchCards();
        } else {
            setLoading(false);
        }
    }, [user]);

    /**
     * Inicializa o cardForm imperativamente — chamada pelo onClick que abre o form.
     * Evita useEffect reativo (StrictMode duplo-mount + race do DOM em dev deixava
     * iframes órfãos que travavam os campos sem F5).
     * Espera: nada. Retorna: void. Idempotente — não recria se já houver instância.
     */
    const initCardFormInstance = useCallback(() => {
        if (cardFormRef.current) return;
        if (!mpInstance || !isConfigured) return;

        let attempts = 0;
        const MAX_ATTEMPTS = 30;

        const tryMount = () => {
            if (cardFormRef.current) return;
            if (!mpInstance || !isConfigured) return;

            const container = document.getElementById('mp-card-number');
            if (!container) {
                if (attempts++ < MAX_ATTEMPTS) {
                    setTimeout(tryMount, 100);
                }
                return;
            }

            try {
                const config = mpInstance.cardForm({
                    amount: '1.0',
                    autoMount: true,
                    iframe: true,
                    form: {
                        id: 'mp-card-form',
                        cardNumber: { id: 'mp-card-number', placeholder: '0000 0000 0000 0000' },
                        expirationDate: { id: 'mp-expiration-date', placeholder: 'MM/AA' },
                        securityCode: { id: 'mp-security-code', placeholder: 'CVV' },
                        cardholderName: { id: 'mp-cardholder-name' },
                        identificationType: { id: 'mp-identification-type' },
                        identificationNumber: { id: 'mp-identification-number' },
                        cardholderEmail: { id: 'mp-cardholder-email' },
                        issuer: { id: 'mp-issuer' },
                        installments: { id: 'mp-installments' }
                    },
                    callbacks: {
                        onFormMounted: (error: unknown) => {
                            if (error) {
                                addToastRef.current('Erro ao carregar campos seguros. Tente recarregar a página.', 'error');
                                cardFormRef.current = null;
                            }
                        },
                        onSubmit: async (event: React.FormEvent) => {
                            event.preventDefault();
                            setSaving(true);

                            try {
                                if (!cardFormRef.current) return;

                                const formData = cardFormRef.current.getCardFormData();
                                if (formData.token) {
                                    await cardService.saveCard(formData.token);
                                    fetchCards();
                                    setShowAddForm(false);
                                    addToastRef.current('Cartão salvo com sucesso!', 'success');
                                    teardownCardFormInstance();
                                } else {
                                    throw new Error('empty_token');
                                }
                            } catch (error: unknown) {
                                console.error(error);
                                addToastRef.current(translateMPError(error), 'error');
                            } finally {
                                setSaving(false);
                            }
                        },
                        onError: (errors: unknown[]) => {
                            console.error('[SavedCardsPage] Erros no cardForm:', errors);
                            addToastRef.current(mapCardFormErrors(errors), 'error');
                            setSaving(false);
                        }
                    }
                });

                cardFormRef.current = config;
            } catch (mountError) {
                console.error('[SavedCardsPage] cardForm mount failed:', mountError);
            }
        };

        setTimeout(tryMount, 0);
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [mpInstance, isConfigured]);

    /**
     * Desmonta a instância MP e zera a ref. Seguro chamar várias vezes.
     */
    const teardownCardFormInstance = useCallback(() => {
        if (!cardFormRef.current) return;
        try {
            cardFormRef.current.unmount();
        } catch {
            // SDK pode lançar se iframe já foi removido; ignoramos.
        }
        cardFormRef.current = null;
    }, []);

    // Cleanup quando o componente desmonta de verdade.
    useEffect(() => {
        return () => {
            teardownCardFormInstance();
        };
    }, [teardownCardFormInstance]);
    const fetchCards = () => {
        setLoading(true);
        cardService.listCards()
            .then(data => setCards(data as Card[]))
            .catch(() => setCards([]))
            .finally(() => setLoading(false));
    };

    const handleDelete = async (cardId: string) => {
        if (!confirm('Tem certeza que deseja remover este cartão?')) return;
        try {
            await cardService.deleteCard(cardId);
            setCards(prev => prev.filter(category => category.id !== cardId));
            addToast('Cartão removido com sucesso!', 'success');
        } catch {
            addToast('Erro ao remover cartão.', 'error');
        }
    };

    const handleFormSubmit = (event: React.FormEvent) => {
        event.preventDefault();
        if (cardFormRef.current) {
            cardFormRef.current.submit();
        }
    };

    if (!user) return null;

    return (
        <div className="w-full pb-12 font-lato">
            <SEO title="Cartões Salvos" description="Gerencie seus cartões de pagamento salvos." />

            <div className="max-w-4xl mx-auto px-4 pt-8">
                {/* Header */}
                <div className="mb-6 flex flex-col md:flex-row md:items-center justify-between gap-4">
                    <div>
                        <h1 className="text-2xl font-bold text-gray-800">Cartões Salvos</h1>
                        <p className="text-gray-500 text-sm mt-1">Gerencie seus métodos de pagamento para compras e assinaturas.</p>
                    </div>
                    <button
                        onClick={() => {
                            if (showAddForm) {
                                teardownCardFormInstance();
                                setShowAddForm(false);
                            } else {
                                setShowAddForm(true);
                                initCardFormInstance();
                            }
                        }}
                        className="flex items-center gap-2 bg-[var(--azul-profundo)] text-white px-5 py-2.5 rounded text-sm font-semibold hover:bg-[#0a1e33] transition-colors"
                    >
                        <Plus size={18} />
                        Adicionar Cartão
                    </button>
                </div>

                {/* Banner de Segurança / Aviso de Configuração */}
                {!isConfigured && !mpLoading ? (
                    <div className="bg-amber-50 rounded-md p-6 mb-8 border border-amber-200 flex items-start gap-4 animate-in fade-in slide-in-from-top-4">
                        <div className="w-12 h-12 flex items-center justify-center bg-amber-100 text-amber-600 rounded-full shrink-0">
                            <AlertTriangle size={24} />
                        </div>
                        <div>
                            <h3 className="text-sm text-amber-900 font-bold uppercase tracking-widest mb-1">Atenção: Configuração Pendente</h3>
                            <p className="text-xs text-amber-800/80 leading-relaxed">
                                A integração com o Mercado Pago ainda não foi concluída pelo administrador.
                                O salvamento de novos cartões estará disponível assim que as chaves de API forem configuradas no Dashboard.
                            </p>
                        </div>
                    </div>
                ) : (
                    <div className="bg-white rounded-md p-4 mb-6 shadow-sm border border-gray-200 flex items-center gap-4">
                        <div className="w-12 h-12 flex items-center justify-center bg-green-50 text-green-600 rounded-full shrink-0">
                            <ShieldCheck size={24} />
                        </div>
                        <div>
                            <p className="text-sm text-gray-800 font-semibold mb-1">Seus dados estão seguros</p>
                            <p className="text-xs text-gray-500">Os cartões são tokenizados pelo Mercado Pago. Nunca armazenamos dados sensíveis do cartão diretamente.</p>
                            <p className="text-[10px] text-amber-600 font-medium mt-2 flex items-center gap-1">
                                <AlertCircle size={10} />
                                Uma pequena cobrança temporária poderá ser feita para validar o cartão e será estornada imediatamente.
                            </p>
                        </div>
                    </div>
                )}

                {/* Formulário para Adicionar Cartão */}
                {showAddForm && (
                    <div className="bg-white rounded-md shadow-sm border border-gray-200 p-8 mb-6 animate-in fade-in slide-in-from-top-4">
                        <h3 className="text-sm font-bold text-[var(--azul-profundo)] mb-6 flex items-center gap-2">
                            <CreditCard size={18} />
                            Novo Cartão de Crédito
                        </h3>

                        {mpLoading ? (
                            <div className="flex flex-col items-center justify-center py-8 text-gray-400">
                                <Loader2 size={32} className="animate-spin mb-2" />
                                <p className="text-xs font-medium uppercase tracking-widest">Carregando Mercado Pago...</p>
                            </div>
                        ) : !isConfigured ? (
                            <div className="text-center py-12 border-2 border-dashed border-gray-200 rounded-lg">
                                <AlertTriangle size={32} className="mx-auto text-amber-500 mb-4 opacity-40" />
                                <p className="text-[10px] uppercase font-bold tracking-widest text-gray-400">Os campos seguros serão carregados automaticamente <br /> após a configuração da Chave Pública no Dashboard.</p>
                            </div>
                        ) : (
                            <div>
                                <form id="mp-card-form" onSubmit={handleFormSubmit} className="space-y-6">
                                <input 
                                    type="email" 
                                    id="mp-cardholder-email" 
                                    value={user.email} 
                                    readOnly 
                                    className="sr-only" 
                                    tabIndex={-1} 
                                    aria-hidden="true" 
                                />
                                <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                                    <div className="md:col-span-2">
                                        <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Número do Cartão</label>
                                        <div id="mp-card-number" className="h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus-within:border-[var(--dourado-suave)] transition-colors text-sm"></div>
                                    </div>

                                    <div className="md:col-span-2">
                                        <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Nome do Titular</label>
                                        <input 
                                            type="text" 
                                            id="mp-cardholder-name" 
                                            placeholder="Como impresso no cartão" 
                                            className="w-full h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus:outline-none focus:border-[var(--dourado-suave)] transition-colors text-sm uppercase" 
                                        />
                                    </div>

                                    <div>
                                        <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Vencimento</label>
                                        <div id="mp-expiration-date" className="h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus-within:border-[var(--dourado-suave)] transition-colors text-sm"></div>
                                    </div>

                                    <div>
                                        <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Código de Segurança</label>
                                        <div id="mp-security-code" className="h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus-within:border-[var(--dourado-suave)] transition-colors text-sm"></div>
                                    </div>

                                    <div>
                                        <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Tipo de Documento</label>
                                        <select id="mp-identification-type" className="w-full h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus:outline-none focus:border-[var(--dourado-suave)] transition-colors text-sm"></select>
                                    </div>

                                    <div>
                                        <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Número do Documento</label>
                                        <input 
                                            type="text" 
                                            id="mp-identification-number" 
                                            className="w-full h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus:outline-none focus:border-[var(--dourado-suave)] transition-colors text-sm" 
                                        />
                                    </div>

                                    {/* Campos ocultos exigidos pelo SDK do MercadoPago para montar o cardForm */}
                                    <select id="mp-issuer" className="hidden" aria-hidden="true"></select>
                                    <select id="mp-installments" className="hidden" aria-hidden="true"></select>
                                </div>

                                <div className="flex gap-4 pt-4">
                                    <button
                                        type="button"
                                        onClick={() => { teardownCardFormInstance(); setShowAddForm(false); }}
                                        className="flex-1 px-6 py-3 border border-gray-300 rounded-md text-xs font-bold uppercase tracking-widest text-gray-500 hover:bg-gray-50 transition-colors"
                                    >
                                        Cancelar
                                    </button>
                                    <button
                                        type="submit"
                                        id="mp-form-submit"
                                        disabled={saving}
                                        className="flex-1 bg-[var(--azul-profundo)] text-white px-6 py-3 rounded-md text-xs font-bold uppercase tracking-widest hover:bg-[#0a1e33] transition disabled:opacity-50 flex items-center justify-center gap-2"
                                    >
                                        {saving ? (
                                            <>
                                                <Loader2 size={16} className="animate-spin" />
                                                Validando...
                                            </>
                                        ) : (
                                            'Salvar Cartão'
                                        )}
                                    </button>
                                </div>
                            </form>
                        </div>
                    )}
                </div>
            )}

                {/* Loading */}
                {loading ? (
                    <div className="flex justify-center items-center h-40">
                        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-500" />
                    </div>
                ) : cards.length === 0 ? (
                    /* Empty State */
                    <div className="bg-white rounded-md shadow-sm border border-dashed border-gray-300 p-12 text-center">
                        <CreditCard size={48} className="mx-auto text-gray-300 mb-4" />
                        <h3 className="text-lg font-medium text-gray-800 mb-2">Nenhum cartão salvo</h3>
                        <p className="text-gray-500 text-sm mb-4">Adicione um cartão para agilizar suas compras e assinaturas recorrentes.</p>
                        <button
                            onClick={() => { setShowAddForm(true); initCardFormInstance(); }}
                            className="text-sm text-blue-600 font-semibold hover:underline"
                        >
                            + Adicionar meu primeiro cartão
                        </button>
                    </div>
                ) : (
                    /* Lista de Cartões */
                    <div className="space-y-3">
                        {cards.map(card => (
                            <div key={card.id} className="bg-white rounded-md shadow-sm border border-gray-200 p-5 flex items-center justify-between hover:shadow-md transition">
                                <div className="flex items-center gap-4">
                                    {/* Ícone / Brand */}
                                    <div className="w-14 h-10 bg-gradient-to-br from-gray-100 to-gray-50 border border-gray-200 rounded-md flex items-center justify-center text-xs font-bold text-gray-600 uppercase">
                                        {card.payment_method?.id || 'CARD'}
                                    </div>

                                    <div>
                                        <p className="text-sm font-semibold text-gray-800">
                                            {brandLogos[card.payment_method?.id || ''] || '💳'} •••• •••• •••• {card.last_four_digits || '****'}
                                        </p>
                                        <p className="text-xs text-gray-500 mt-0.5">
                                            {card.cardholder?.name || 'Titular'} · Vence {card.expiration_month}/{card.expiration_year}
                                        </p>
                                    </div>
                                </div>

                                <button
                                    onClick={() => handleDelete(card.id)}
                                    className="p-2 text-red-500 hover:bg-red-50 rounded-md transition"
                                    title="Remover cartão"
                                >
                                    <Trash2 size={18} />
                                </button>
                            </div>
                        ))}
                    </div>
                )}
            </div>
        </div>
    );
};

export default SavedCardsPage;
