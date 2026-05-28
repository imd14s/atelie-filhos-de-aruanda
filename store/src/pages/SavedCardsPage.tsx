import React, { useState, useEffect, useRef } from 'react';
import { CreditCard, Plus, Trash2, ShieldCheck, AlertTriangle, Loader2, AlertCircle } from 'lucide-react';
import SEO from '../components/SEO';
import { useOutletContext } from 'react-router-dom';
import cardService from '../services/cardService';
import { useMercadoPago } from '../hooks/useMercadoPago';
import { CardPayment } from '@mercadopago/sdk-react';
import { User, Card } from '../types';
import { translateMPError } from '../utils/paymentUtils';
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
    const { loading: mpLoading, isConfigured } = useMercadoPago();
    const [cards, setCards] = useState<Card[]>([]);
    const [loading, setLoading] = useState<boolean>(true);
    const [showAddForm, setShowAddForm] = useState<boolean>(false);
    const [saving, setSaving] = useState<boolean>(false);
    // Guarda contra loop infinito: quando o Brick falha na INICIALIZAÇÃO
    // (ex: amount inválido para os métodos disponíveis), o onError chama
    // addToast, que dispara re-render do componente, que re-monta o
    // <CardPayment>, que falha de novo, que chama addToast, ad infinitum.
    // Ao setar brickFatalError, paramos de renderizar o <CardPayment> e
    // mostramos uma mensagem estática — quebra o loop e dá ao usuário ação.
    const [brickFatalError, setBrickFatalError] = useState<string | null>(null);
    const { addToast } = useToast();
    // Ref mantém o callback mais recente sem invalidar o Brick a cada re-render.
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
                        onClick={() => setShowAddForm(prev => !prev)}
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

                {/* Formulário para Adicionar Cartão — <CardPayment> Brick.
                    Por design do Brick: o amount é obrigatório (não há modo "só salvar"),
                    então enviamos 0.01 simbólico — o token gerado vai para cardService.saveCard
                    que registra o cartão no customer MP sem cobrar nada de fato. */}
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
                        ) : brickFatalError ? (
                            <div className="text-center py-12 border-2 border-dashed border-red-200 rounded-lg bg-red-50/50">
                                <AlertTriangle size={32} className="mx-auto text-red-500 mb-4" />
                                <p className="text-xs text-red-700 font-medium mb-4">{brickFatalError}</p>
                                <button
                                    onClick={() => { setBrickFatalError(null); setShowAddForm(false); }}
                                    className="text-xs text-blue-600 font-semibold hover:underline"
                                >
                                    Voltar
                                </button>
                            </div>
                        ) : (
                            <CardPayment
                                /*
                                 * IMPORTANTE: amount mínimo do Brick é >= R$ 1,00.
                                 * Valores muito baixos (ex: 0.01) causam
                                 * card_payment_brick_initialization_failed e iniciam
                                 * loop infinito com onError → addToast → re-render.
                                 * O amount aqui é SIMBÓLICO — o token gerado vai para
                                 * cardService.saveCard que registra no customer MP
                                 * sem disparar /v1/payments. Usamos 10 para margem
                                 * confortável com qualquer bandeira.
                                 */
                                id="cardPaymentBrick_saved"
                                initialization={{
                                    amount: 10,
                                    payer: { email: user.email || undefined }
                                }}
                                customization={{
                                    visual: {
                                        hideFormTitle: true,
                                        // texts.formSubmit muda o texto do botão "Pagar" para "Salvar Cartão".
                                        // Não tipado em ICardPaymentBrickVisual mas documentado em
                                        // sdk-js/docs/bricks/card-payment.md (CustomTexts).
                                        texts: { formSubmit: 'Salvar Cartão' }
                                    } as unknown as object
                                }}
                                onSubmit={async (cardFormData) => {
                                    setSaving(true);
                                    try {
                                        if (!cardFormData.token) {
                                            throw new Error('empty_token');
                                        }
                                        await cardService.saveCard(cardFormData.token);
                                        fetchCards();
                                        setShowAddForm(false);
                                        addToastRef.current('Cartão salvo com sucesso!', 'success');
                                    } catch (error: unknown) {
                                        console.error('[SavedCardsPage] Erro ao salvar cartão:', error);
                                        addToastRef.current(translateMPError(error), 'error');
                                    } finally {
                                        setSaving(false);
                                    }
                                }}
                                onError={(brickError) => {
                                    const brickErr = brickError as { type?: string; cause?: string; message?: string };
                                    console.error('[SavedCardsPage] CardPayment Brick error:', brickError);

                                    // Erro crítico de inicialização → setar fatal flag, NÃO chamar
                                    // addToast (evita loop). O JSX vai re-renderizar mostrando o painel
                                    // de erro estático em vez do <CardPayment>.
                                    if (brickErr.type === 'critical' || brickErr.cause?.includes('initialization_failed')) {
                                        setBrickFatalError(
                                            'Não foi possível carregar o formulário de cartão agora. ' +
                                            'Tente novamente em instantes ou entre em contato com o suporte.'
                                        );
                                        return;
                                    }

                                    // Erros não-críticos (validação de campo, etc): mostrar toast normal.
                                    addToastRef.current(translateMPError(brickError), 'error');
                                    setSaving(false);
                                }}
                            />
                        )}

                        {saving && (
                            <div className="mt-4 flex items-center justify-center gap-2 text-xs text-gray-500">
                                <Loader2 size={14} className="animate-spin" />
                                Validando cartão...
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
                            onClick={() => setShowAddForm(true)}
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
