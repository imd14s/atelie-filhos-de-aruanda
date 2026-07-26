import React, { useState, useEffect, useCallback } from 'react';
import { useParams, Link, useOutletContext } from 'react-router-dom';
import { Package, Truck, CreditCard, MapPin, Clock, CheckCircle, Loader2, AlertCircle, LucideIcon, Star, X, Phone, ExternalLink, Calendar, MessageCircle, Copy, CheckCircle2 } from 'lucide-react';
import SEO from '../components/SEO';
import ReviewForm from '../components/ReviewForm';
import Button from '../components/ui/Button';
import OrderStepper from '../components/OrderStepper';
import OrderTimeline from '../components/OrderTimeline';
import { orderService } from '../services/orderService';
import { getImageUrl, resolveMainMedia } from '../utils/imageUtils';
import { buildProductPath } from '../utils/productUtils';
import { User, Order } from '../types';

interface UserContext {
    user: User | null;
}

interface StatusConfig {
    label: string;
    color: string;
    icon: LucideIcon;
}

const statusMap: Record<string, StatusConfig> = {
    PENDING:          { label: 'Pendente',   color: 'bg-yellow-100 text-yellow-700', icon: Clock },
    PAID:             { label: 'Pago',       color: 'bg-blue-100 text-blue-700',     icon: CreditCard },
    SHIPPED:          { label: 'Enviado',    color: 'bg-indigo-100 text-indigo-700', icon: Truck },
    OUT_FOR_DELIVERY: { label: 'A Caminho',  color: 'bg-blue-100 text-blue-700',     icon: Truck },
    DELIVERED:        { label: 'Entregue',   color: 'bg-green-100 text-green-700',   icon: CheckCircle },
    CANCELED:         { label: 'Cancelado',  color: 'bg-red-100 text-red-700',       icon: AlertCircle },
};

const OrderDetailPage: React.FC = () => {
    const { id } = useParams<{ id: string }>();
    const { user } = useOutletContext<UserContext>();
    const [order, setOrder] = useState<Order | null>(null);
    const [loading, setLoading] = useState<boolean>(true);
    const [error, setError] = useState<string>('');

    const [isCancelling, setIsCancelling] = useState(false);
    const [showCancelModal, setShowCancelModal] = useState(false);
    const [showWhatsAppModal, setShowWhatsAppModal] = useState(false);
    const [cancelReason, setCancelReason] = useState('');

    const [reviewItem, setReviewItem] = useState<{ productId: string; orderId: string; productName: string; images?: string[] } | null>(null);
    const [reviewedItems, setReviewedItems] = useState<Set<string>>(new Set());
    const [confirmingDelivery, setConfirmingDelivery] = useState(false);
    const [isUpdatingStatus, setIsUpdatingStatus] = useState(false);
    const [copiedTracking, setCopiedTracking] = useState(false);

    const fetchOrder = useCallback(() => {
        if (id) {
            orderService.getOrderById(id)
                .then(data => setOrder(data))
                .catch(() => setError('Pedido não encontrado.'))
                .finally(() => setLoading(false));
        }
    }, [id]);

    useEffect(() => {
        fetchOrder();
    }, [id, fetchOrder]);

    // Polling de status para PIX
    useEffect(() => {
        let intervalId: ReturnType<typeof setInterval>;

        if (id && order && order.status === 'PENDING' && order.paymentMethod === 'pix') {
            intervalId = setInterval(async () => {
                try {
                    const updatedOrder = await orderService.getOrderById(id);
                    if (updatedOrder.status === 'PAID') {
                        setOrder(updatedOrder);
                        clearInterval(intervalId);
                    }
} catch (error) {
  console.error("Erro no polling de status:", error);
                }
            }, 5000);
        }

        return () => {
            if (intervalId) clearInterval(intervalId);
        };
    }, [id, order]);

    const handleCancelOrder = async () => {
        if (!id) return;
        setIsCancelling(true);
        try {
            await orderService.cancelOrder(id, cancelReason || 'Cancelado pelo cliente (Direito de Arrependimento)');
            setShowCancelModal(false);
            fetchOrder();
            window.dispatchEvent(new CustomEvent('show-alert', { detail: 'Pedido cancelado com sucesso.' }));
} catch (error) {
  console.error("Erro ao cancelar", error);
            window.dispatchEvent(new CustomEvent('show-alert', { detail: 'Não foi possível cancelar o pedido.' }));
        } finally {
            setIsCancelling(false);
        }
    };

    const handleConfirmDelivery = async () => {
        if (!id) return;
        setIsUpdatingStatus(true);
        try {
            await orderService.markAsDelivered(id);
            fetchOrder();
            setConfirmingDelivery(false);
            window.dispatchEvent(new CustomEvent('show-alert', { detail: 'Recebimento confirmado! Agora você pode avaliar os produtos.' }));
        } catch (error) {
  console.error(error);
        setError('Não foi possível carregar os dados. Tente novamente.');
            window.dispatchEvent(new CustomEvent('show-alert', { detail: 'Erro ao confirmar recebimento. Tente novamente.' }));
        } finally {
            setIsUpdatingStatus(false);
        }
    };

    const handleReviewSubmitted = (productId: string, orderId: string) => {
        setReviewedItems(prev => new Set([...prev, `${orderId}:${productId}`]));
        setReviewItem(null);
    };

    const handleCopyTracking = async () => {
        if (!order?.trackingCode) return;
        try {
            await navigator.clipboard.writeText(order.trackingCode);
            setCopiedTracking(true);
            setTimeout(() => setCopiedTracking(false), 2000);
        } catch (error) {
            console.error('Failed to copy tracking code:', error);
        }
    };

    if (!user) return null;

    if (loading) return (
        <div className="flex justify-center items-center h-64">
            <Loader2 className="animate-spin text-blue-500" size={28} />
        </div>
    );

    if (error || !order) return (
        <div className="max-w-4xl mx-auto px-4 pt-8 text-center">
            <AlertCircle size={48} className="mx-auto text-gray-300 mb-4" />
            <h2 data-testid="order-detail-error" className="text-lg font-semibold text-gray-700 mb-2">{error || 'Pedido não encontrado'}</h2>
            <Link to="/perfil/compras" className="text-blue-500 text-sm hover:underline">← Voltar para compras</Link>
        </div>
    );

    const STATUS = statusMap[order.status] || statusMap.PENDING;
	const subtotal = order.totalAmount || order.total || 0;
	const shipping = order.shippingCost || 0;
	const discount = order.discount || 0;
	const total = order.finalTotal ?? (subtotal + shipping - discount);
	const installmentValue = order.paidAmount && order.installments
		? order.paidAmount / order.installments
		: (order.installments ? total / order.installments : total);
    const createdAt = order.createdAt ? new Date(order.createdAt).toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit' }) : '—';

    return (
        <div className="w-full pb-12 font-lato">
            <SEO title="Pedido" />

            <div className="max-w-4xl mx-auto px-4 pt-8">
                {/* Header */}
                <div className="bg-white rounded-md shadow-sm border border-gray-200 p-6 mb-6">
                    <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                        <div>
                            <h1 className="text-2xl font-playfair font-bold text-[var(--azul-profundo)] mb-1">
                                Detalhes do Pedido
                            </h1>
                            <div className="flex flex-col gap-0.5">
                                <p className="text-xs text-gray-400">{createdAt}</p>
                            </div>
                        </div>
                    </div>

                    {/* Rastreio — acima do stepper */}
                    {order.trackingCode ? (
                        <div className="mt-4 pt-4 border-t border-gray-100">
                            <p className="text-xs font-bold text-gray-500 uppercase tracking-widest mb-2 flex items-center gap-1.5">
                                <Truck size={13} /> Código de Rastreio
                            </p>
                            <div className="flex items-center gap-2">
                                <p className="flex-1 text-sm font-mono text-gray-800 bg-gray-50 px-3 py-2 rounded border border-gray-200 select-all">
                                    {order.trackingCode}
                                </p>
                                <button
                                    onClick={handleCopyTracking}
                                    className="shrink-0 p-2 text-gray-500 hover:text-gray-700 bg-gray-100 hover:bg-gray-200 rounded transition-colors"
                                    aria-label="Copiar código de rastreio"
                                    title={copiedTracking ? 'Copiado!' : 'Copiar código'}
                                >
                                    {copiedTracking ? <CheckCircle2 size={16} className="text-green-600" /> : <Copy size={16} />}
                                </button>
                            </div>
                            <div className="flex flex-wrap gap-2">
                                {order.shippingProvider?.toLowerCase().includes('correios') && (
                                    <a
                                        href={`https://link.mercadolivre.com.br/tracking/${order.trackingCode}`}
                                        target="_blank"
                                        rel="noopener noreferrer"
                                        className="inline-flex items-center gap-1 text-xs text-indigo-600 hover:text-indigo-800 bg-indigo-50 px-3 py-1.5 rounded-md border border-indigo-100"
                                    >
                                        <ExternalLink size={12} /> Rastrear nos Correios
                                    </a>
                                )}
                                {order.shippingProvider?.toLowerCase().includes('jadlog') && (
                                    <a
                                        href={`https://www.jadlog.com.br/tracking?trackingCode=${order.trackingCode}`}
                                        target="_blank"
                                        rel="noopener noreferrer"
                                        className="inline-flex items-center gap-1 text-xs text-indigo-600 hover:text-indigo-800 bg-indigo-50 px-3 py-1.5 rounded-md border border-indigo-100"
                                    >
                                        <ExternalLink size={12} /> Rastrear na Jadlog
                                    </a>
                                )}
                            </div>
                        </div>
                    ) : (order.status === 'SHIPPED' || order.status === 'OUT_FOR_DELIVERY') ? (
                        <div className="mt-4 pt-4 border-t border-gray-100">
                            <p className="text-xs font-bold text-gray-500 uppercase tracking-widest mb-1 flex items-center gap-1.5">
                                <Truck size={13} /> Rastreio
                            </p>
                            <p className="text-xs text-gray-400">
                                O código será disponibilizado assim que a transportadora processar o envio.
                            </p>
                        </div>
                    ) : null}

                    {/* Stepper de Progresso */}
                    <div className="mt-6 pt-6 border-t border-gray-100">
                        <OrderStepper currentStatus={order.status} />
                    </div>

                    {/* Data Estimada de Entrega */}
                    {order.estimatedDeliveryDate && (order.status === 'SHIPPED' || order.status === 'OUT_FOR_DELIVERY') && (
                        <div className="mt-4 flex items-center gap-2 text-sm text-gray-600">
                            <Calendar size={16} className="text-blue-500" />
                            <span>Previsão de entrega: <strong className="text-gray-800">
                                {new Date(order.estimatedDeliveryDate).toLocaleDateString('pt-BR', { day: 'numeric', month: 'short' })}
                            </strong></span>
                        </div>
                    )}
                </div>

                <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                    {/* Itens do Pedido */}
                    <div className="lg:col-span-2 bg-white rounded-md shadow-sm border border-gray-200 overflow-hidden">
                        <div className="px-6 py-4 bg-gray-50 border-b border-gray-200">
                            <h2 className="text-sm font-bold text-gray-800 flex items-center gap-2">
                                <Package size={16} /> Produtos Adquiridos
                            </h2>
                        </div>
                        <div className="divide-y divide-gray-100">
{(order.items || []).map((item, itemIndex) => (
  <div key={itemIndex} className="p-6 flex items-center gap-4">
                                    <Link 
                                        to={buildProductPath(item.productSlug)}
                                        className="w-16 h-16 shrink-0 border border-gray-200 rounded p-1 flex items-center justify-center overflow-hidden bg-gray-50 hover:border-blue-300 transition-colors"
                                    >
                                        <img
                                            src={getImageUrl(item.productImage || resolveMainMedia(item.product || { images: [] }))}
                                            alt={item.name}
onError={(event: React.SyntheticEvent<HTMLImageElement, Event>) => {
  const target = event.target as HTMLImageElement;
                                                target.src = '/images/default.webp';
                                            }}
                                            className="max-w-full max-h-full object-contain"
                                        />
                                    </Link>
                                    <div className="flex-1">
						<Link
							to={buildProductPath(item.productSlug)}
							className="text-sm font-semibold text-gray-800 hover:text-blue-600 transition-colors block mb-0.5"
						>
							{item.productName || item.product?.name || item.product?.title || 'Produto'}
						</Link>
						{(item.color || item.size) && (
							<span className="text-xs text-gray-400">
								{item.color && <>{item.color}</>}{item.color && item.size && ' / '}{item.size && <>{item.size}</>}
							</span>
						)}
                                        <p className="text-xs text-gray-400">Qtd: {item.quantity}</p>
                                    </div>
                                    <div className="text-sm font-bold text-gray-800">
                                        {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(item.totalPrice || item.subtotal || ((item.unitPrice || item.price || 0) * item.quantity) || 0)}
                                    </div>
                                    {order.status === 'DELIVERED' && !reviewedItems.has(item.productId) && (
                                        <button
                                            onClick={() => setReviewItem({ 
                                                productId: item.productId, 
                                                orderId: order.id,
                                                productName: item.productName || item.product?.name || item.name || 'Produto',
                                                images: item.productImage ? [item.productImage] : (item.image ? [item.image] : undefined)
                                            })}
                                            className="p-2 text-blue-500 hover:bg-blue-50 rounded-full transition-colors"
                                            title="Avaliar este produto"
                                        >
                                            <Star size={20} />
                                        </button>
                                    )}
                                </div>
                            ))}
                        </div>
                    </div>

                    {/* Painel Lateral */}
                    <div className="space-y-4">
                        {/* Resumo Financeiro */}
                        <div className="bg-white rounded-md shadow-sm border border-gray-200 p-6">
                            <h3 className="text-sm font-bold text-gray-800 mb-4">Resumo</h3>
                            <div className="space-y-2 text-sm">
                                <div className="flex justify-between text-gray-600">
                                    <span>Subtotal</span>
                                    <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(subtotal)}</span>
                                </div>
{shipping > 0 && (
                    <div className="flex justify-between text-gray-600">
                        <span>Frete{order.shippingServiceName ? ` (${order.shippingServiceName})` : ''}</span>
                        <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(shipping)}</span>
                    </div>
                )}
                {shipping === 0 && order.items && order.items.length > 0 && (
                    <div className="flex justify-between text-green-600 text-xs">
                        <span>Frete</span>
                        <span className="font-bold">Grátis</span>
                    </div>
                )}
                                {discount > 0 && (
                                    <div className="flex justify-between text-green-600 font-bold">
                                        <span>Desconto</span>
                                        <span>-{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(discount)}</span>
                                    </div>
                                )}
      <div className="flex justify-between text-gray-800 font-bold text-base pt-2 border-t border-gray-100">
        <span>Total</span>
        <span data-testid="order-total">{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(total)}</span>
      </div>
      {order.paymentMethod === 'pix' && (
        <div className="flex justify-between text-indigo-600 text-xs pt-2">
          <span>Pagamento</span>
          <span>Pago via PIX (à vista)</span>
        </div>
      )}
		{order.installments && order.installments > 1 && order.paymentMethod !== 'pix' && (
			<div className="flex justify-between text-indigo-600 text-xs pt-2">
				<span>Parcelamento</span>
				<span>{order.installments}x de {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(installmentValue)}</span>
			</div>
		)}
      {order.shippingProvider && (
        <div className="flex justify-between text-gray-500 text-xs pt-1">
          <span>Transportadora</span>
          <span>{order.shippingProvider}{order.shippingServiceName ? ` — ${order.shippingServiceName}` : ''}</span>
        </div>
      )}
      </div>

                            {/* Botão de Cancelamento (Art. 49 CDC) */}
                            {order.status !== 'CANCELED' && (
                                <button
                                    onClick={() => {
                                        if (order.status === 'PENDING' || order.status === 'PAID') {
                                            setShowCancelModal(true);
                                        } else {
                                            setShowWhatsAppModal(true);
                                        }
                                    }}
                                    className="w-full mt-6 py-2.5 border border-red-200 text-red-600 text-xs font-bold uppercase tracking-widest rounded hover:bg-red-50 transition-colors"
                                >
                                    Cancelar Pedido
                                </button>
                            )}

                            {/* Botão de Confirmação de Entrega */}
                            {(order.status === 'SHIPPED') && (
                                <button
                                    onClick={() => setConfirmingDelivery(true)}
                                    className="w-full mt-4 py-3 bg-green-600 text-white text-xs font-bold uppercase tracking-widest rounded hover:bg-green-700 transition-colors shadow-sm flex items-center justify-center gap-2"
                                >
                                    <CheckCircle size={14} /> Já recebi meu pedido
                                </button>
                            )}
                        </div>

                        {/* Endereço */}
                        {order.shippingAddress && (
                            <div className="bg-white rounded-md shadow-sm border border-gray-200 p-6">
                                <h3 className="text-sm font-bold text-gray-800 mb-3 flex items-center gap-2">
                                    <MapPin size={14} /> Endereço de Entrega
                                </h3>
                                <p className="text-sm text-gray-600 leading-relaxed">
                                    {typeof order.shippingAddress === 'string'
                                        ? order.shippingAddress
                                        : `${order.shippingAddress.street}, ${order.shippingAddress.number} - ${order.shippingAddress.neighborhood}, ${order.shippingAddress.city} - ${order.shippingAddress.state}`}
                                </p>
                            </div>
                        )}

                        {/* Motivo do Cancelamento */}
                        {order.status === 'CANCELED' && order.cancelReason && (
                            <div className="p-4 bg-red-50 border border-red-100 rounded flex gap-3">
                                <AlertCircle className="text-red-500 shrink-0" size={20} />
                                <div>
                                    <h4 className="text-sm font-bold text-red-800 mb-1">Motivo do Cancelamento</h4>
                                    <p className="text-sm text-red-600 italic">"{order.cancelReason}"</p>
                                </div>
                            </div>
                        )}

                        {/* Rastreio de Devolução (Logística Reversa) */}
                        {order.reverseTrackingCode && (
                            <div className="bg-orange-50 rounded-md shadow-sm border border-orange-200 p-6">
                                <h3 className="text-sm font-bold text-orange-800 mb-3 flex items-center gap-2">
                                    <Truck size={14} className="rotate-180" /> Rastreio de Devolução
                                </h3>
                                <p className="text-xs text-orange-700 mb-2">
                                    Utilize este código para realizar a postagem de devolução nos Correios:
                                </p>
                                <p className="text-base text-orange-900 font-mono bg-white px-3 py-2 rounded border border-orange-200 font-bold text-center">
                                    {order.reverseTrackingCode}
                                </p>
                                <p className="text-[10px] text-orange-600 mt-2 italic text-center uppercase tracking-wider font-bold">
                                    Postagem sem custos para você
                                </p>
                            </div>
                        )}

                        {/* Histórico do Pedido */}
                        {order.statusHistory && order.statusHistory.length > 0 && (
                            <div className="bg-white rounded-md shadow-sm border border-gray-200 p-6">
                                <h3 className="text-sm font-bold text-gray-800 mb-4">Histórico do Pedido</h3>
                                <OrderTimeline history={order.statusHistory} />
                            </div>
                        )}

                        {/* Link de Suporte */}
                        <a
                            href="https://wa.me/5511963212172"
                            target="_blank"
                            rel="noopener noreferrer"
                            aria-label="Entrar em contato via WhatsApp"
                            className="w-full py-2.5 border border-gray-200 text-gray-500 text-[10px] font-bold uppercase tracking-widest rounded hover:bg-gray-50 transition-colors flex items-center justify-center gap-2"
                        >
                            <MessageCircle size={14} /> Precisa de ajuda?
                        </a>
                    </div>
                </div>
            </div>

            {/* Modal de Cancelamento */}
            {showCancelModal && (
                <div className="fixed inset-0 z-[1000] bg-[#0f2A44]/60 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-[#F7F7F4] w-full max-w-md rounded-sm shadow-2xl overflow-hidden relative">
                        <div className="p-8 md:p-10">
                            <h3 className="text-lg font-playfair font-bold text-[var(--azul-profundo)] mb-2">
                                Confirmar Cancelamento?
                            </h3>
                            <p className="text-sm text-[#0f2A44]/60 mb-6 leading-relaxed">
                                Conforme o Art. 49 do CDC, você tem o direito de desistência. O pedido será cancelado e o estorno processado.
                            </p>
                            
                            <label className="block text-[10px] font-bold text-[#0f2A44]/40 uppercase tracking-widest mb-1">Motivo (Opcional)</label>
                            <textarea
                                value={cancelReason}
                                onChange={(event) => setCancelReason(event.target.value)}
                                className="w-full bg-white border border-[#0f2A44]/10 rounded-sm p-3 text-sm focus:border-[#C9A24D] outline-none h-24 resize-none transition-colors"
                                placeholder="Ex: Desisti da compra, encontrei outro preço..."
                            />
                        </div>
                        <div className="flex border-t border-gray-100">
                            <button
                                onClick={() => setShowCancelModal(false)}
                                className="flex-1 py-5 text-xs font-bold uppercase tracking-widest text-gray-500 hover:bg-gray-50 transition-colors"
                                disabled={isCancelling}
                            >
                                Voltar
                            </button>
                            <button
                                onClick={handleCancelOrder}
                                data-testid="confirm-cancel-button"
                                className="flex-1 py-5 text-xs font-bold uppercase tracking-widest text-red-600 hover:bg-red-50 transition-colors border-l border-gray-100 flex items-center justify-center gap-2"
                                disabled={isCancelling}
                            >
                                {isCancelling ? <Loader2 className="animate-spin" size={16} /> : 'Confirmar'}
                            </button>
                        </div>
                    </div>
                </div>
            )}

            {/* Confirm Delivery Modal */}
            {confirmingDelivery && (
                <div className="fixed inset-0 z-[1000] bg-[#0f2A44]/60 flex items-center justify-center p-4 backdrop-blur-sm">
                    <div className="bg-[#F7F7F4] w-full max-w-md rounded-sm shadow-2xl relative overflow-hidden">
                        <div className="p-8 md:p-10">
                            <h3 className="font-playfair text-2xl text-[#0f2A44] mb-4">Confirmar Recebimento?</h3>
                            <p className="font-lato text-sm text-[#0f2A44]/60 mb-8 leading-relaxed">
                                Ao confirmar, você informa que o produto chegou em suas mãos em perfeito estado. 
                                Isso nos ajuda a garantir a qualidade da entrega.
                            </p>
                            <div className="flex gap-4">
                                <Button
                                    variant="outline"
                                    onClick={() => setConfirmingDelivery(false)}
                                    className="flex-1 py-4"
                                >
                                    Voltar
                                </Button>
                                <Button
                                    variant="gold"
                                    onClick={handleConfirmDelivery}
                                    isLoading={isUpdatingStatus}
                                    className="flex-1 py-4"
                                    data-testid="confirm-delivery-button"
                                >
                                    Sim, Recebi
                                </Button>
                            </div>
                        </div>
                    </div>
                </div>
            )}

            {/* Review Modal */}
            {reviewItem && (
                <div className="fixed inset-0 z-[1000] bg-[#0f2A44]/60 flex items-center justify-center p-4 backdrop-blur-sm">
                    <div className="bg-[#F7F7F4] w-full max-w-xl rounded-sm shadow-2xl relative max-h-[90vh] overflow-y-auto font-lato">
                        <button
                            onClick={() => setReviewItem(null)}
                            className="absolute top-4 right-4 text-[#0f2A44]/40 hover:text-[#0f2A44] transition-colors p-2"
                        >
                            <X size={20} />
                        </button>
                        <div className="p-8 md:p-10">
                            <div className="mb-6 flex items-center gap-4 border-b border-[#0f2A44]/10 pb-6">
                                <div className="w-16 h-16 shrink-0 border border-[#0f2A44]/10 rounded-sm p-1 flex items-center justify-center bg-white shadow-sm">
                                    <img
                                        src={getImageUrl(resolveMainMedia({ images: reviewItem.images || [] }))}
                                        alt={reviewItem.productName}
onError={(event: React.SyntheticEvent<HTMLImageElement, Event>) => {
  const target = event.target as HTMLImageElement;
  target.src = '/images/default.webp';
}}
className="max-w-full max-h-full object-contain mix-blend-multiply"
                                    />
                                </div>
                                <div>
                                    <h3 className="font-playfair text-2xl text-[#0f2A44] mb-1">Avaliar Produto</h3>
                                    <p className="font-lato text-xs uppercase tracking-widest text-[#C9A24D]">{reviewItem.productName}</p>
                                </div>
                            </div>
                            <ReviewForm
                                productId={reviewItem.productId}
                                orderId={reviewItem.orderId}
                                onReviewSubmitted={() => handleReviewSubmitted(reviewItem.productId, reviewItem.orderId)}
                            />
                        </div>
                    </div>
                </div>
            )}
            {/* Modal de Suporte via WhatsApp */}
            {showWhatsAppModal && (
                <div className="fixed inset-0 z-[1000] bg-[#0f2A44]/60 backdrop-blur-sm flex items-center justify-center p-4">
                    <div className="bg-[#F7F7F4] w-full max-w-md rounded-sm shadow-2xl relative overflow-hidden">
                        <button
                            onClick={() => setShowWhatsAppModal(false)}
                            className="absolute top-4 right-4 text-[#0f2A44]/40 hover:text-[#0f2A44] transition-colors p-2"
                        >
                            <X size={20} />
                        </button>
                        <div className="p-8 md:p-10">
                            <div className="w-16 h-16 bg-blue-50 text-blue-600 rounded-full flex items-center justify-center mb-6">
                                <Phone size={32} />
                            </div>
                            <h3 className="text-2xl font-playfair font-bold text-[var(--azul-profundo)] mb-4">
                                Suporte Necessário
                            </h3>
                            <div className="space-y-4 text-sm text-[#0f2A44]/70 leading-relaxed font-lato">
                                <p>
                                    Como seu pedido já está <strong className="text-[var(--azul-profundo)]">{STATUS.label.toLowerCase()}</strong>, o cancelamento automático não é mais possível pelo portal.
                                </p>
                                <p>
                                    Para solicitar o cancelamento ou devolução (Direito de Arrependimento), por favor entre em contato com nossa central de atendimento via WhatsApp:
                                </p>
                            </div>

                            <div className="mt-8 space-y-3">
                                <a 
                                    href="https://wa.me/5511963212172" 
                                    target="_blank" 
                                    rel="noopener noreferrer"
                                    className="flex items-center justify-between p-4 bg-white border border-gray-200 rounded-md hover:border-[#C9A24D] hover:shadow-md transition-all group"
                                >
                                    <div className="flex items-center gap-3">
                                        <div className="p-2 bg-green-50 text-green-600 rounded-md group-hover:bg-green-100 transition-colors">
                                            <Phone size={18} />
                                        </div>
                                        <span className="text-sm font-bold text-[#0f2A44]">Sup. Axé (1)</span>
                                    </div>
                                    <span className="text-xs text-[#0f2A44]/40 font-mono">(11) 96321-2172</span>
                                </a>
                                <a 
                                    href="https://wa.me/5511953482232" 
                                    target="_blank" 
                                    rel="noopener noreferrer"
                                    className="flex items-center justify-between p-4 bg-white border border-gray-200 rounded-md hover:border-[#C9A24D] hover:shadow-md transition-all group"
                                >
                                    <div className="flex items-center gap-3">
                                        <div className="p-2 bg-green-50 text-green-600 rounded-md group-hover:bg-green-100 transition-colors">
                                            <Phone size={18} />
                                        </div>
                                        <span className="text-sm font-bold text-[#0f2A44]">Sup. Axé (2)</span>
                                    </div>
                                    <span className="text-xs text-[#0f2A44]/40 font-mono">(11) 95348-2232</span>
                                </a>
                            </div>

                            <button
                                onClick={() => setShowWhatsAppModal(false)}
                                className="w-full mt-8 py-4 text-xs font-bold uppercase tracking-widest text-gray-500 hover:text-[#0f2A44] transition-colors"
                            >
                                Talvez mais tarde
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default OrderDetailPage;
