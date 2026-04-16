import React, { useState, useEffect } from 'react';
import { Link, useNavigate, useOutletContext } from 'react-router-dom';
import { Search, ShoppingBag, Package, Zap, MessageCircle, Star, X, MapPin } from 'lucide-react';
import SEO from '../components/SEO';
import ReviewForm from '../components/ReviewForm';
import Button from '../components/ui/Button';
import api from '../services/api';
import { cartService } from '../services/cartService';
import { getImageUrl, resolveMainMedia } from '../utils/imageUtils';
import { User, Order } from '../types';
import analyticsService from '../services/analyticsService';

interface UserContext {
    user: User | null;
}

interface ReviewItem {
    productId: string;
    orderId: string;
    productName: string;
    images?: string[];
}

const OrdersPage: React.FC = () => {
    const navigate = useNavigate();
    const { user } = useOutletContext<UserContext>();
    const [orders, setOrders] = useState<Order[]>([]);
    const [loading, setLoading] = useState<boolean>(true);
    const [reviewItem, setReviewItem] = useState<ReviewItem | null>(null);
    const [reviewedItems, setReviewedItems] = useState<Set<string>>(new Set());
    const [searchTerm, setSearchTerm] = useState<string>('');
    const [confirmingDelivery, setConfirmingDelivery] = useState<Order | null>(null);
    const [isUpdatingStatus, setIsUpdatingStatus] = useState(false);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        const userId = user?.id || user?.googleId;
        if (userId) {
            fetchOrders(userId);
            fetchReviewedItems(userId);
        } else {
            setLoading(false);
        }
    }, [user]);

    const fetchReviewedItems = (userId: string) => {
        api.get('/reviews/my')
            .then(res => {
                const keys = new Set<string>(res.data.map((r: { orderId?: string; productId: string }) => 
                    r.orderId ? `${r.orderId}:${r.productId}` : r.productId
                ));
                setReviewedItems(prev => new Set([...prev, ...keys]));
            })
            .catch(err => console.error("Error fetching reviewed items:", err));
    };

    const fetchOrders = (userId: string, isSilent = false) => {
        if (!isSilent) setLoading(true);
        api.get(`/orders/user/${userId}`)
            .then(res => {
                setOrders(res.data);
                if (!isSilent) setLoading(false);
            })
            .catch(err => {
                console.error("Error fetching orders:", err);
                setError("Não foi possível carregar seus pedidos.");
                if (!isSilent) setLoading(false);
            });
    };

    // Atualização dinâmica ao focar a janela
    useEffect(() => {
        const handleFocus = () => {
            const userId = user?.id || user?.googleId;
            if (userId) {
                fetchOrders(userId, true); // Refresh silencioso
            }
        };

        window.addEventListener('focus', handleFocus);
        return () => window.removeEventListener('focus', handleFocus);
    }, [user]);

    const handleReviewSubmitted = (productId: string, orderId: string) => {
        const key = `${orderId}:${productId}`;
        setReviewedItems(prev => new Set([...prev, key]));
        setReviewItem(null);
    };

    const handleConfirmDelivery = async () => {
        if (!confirmingDelivery) return;
        setIsUpdatingStatus(true);
        try {
            // Usando o orderService recém-atualizado
            await api.put(`/orders/${confirmingDelivery.id}/delivered`, {}, {
                headers: { 'X-Tenant-ID': 'atelie-aruanda' } // Fallback seTENANT_HEADER não estiver disponível globalmente aqui
            });
            
            // Atualizar estado local para refletir a mudança imediatamente
            setOrders(prev => prev.map(o => 
                o.id === confirmingDelivery.id ? { ...o, status: 'DELIVERED' } : o
            ));
            
            setConfirmingDelivery(null);
            window.dispatchEvent(new CustomEvent('show-alert', { detail: 'Recebimento confirmado! Agora você pode avaliar os produtos.' }));
        } catch (error) {
            console.error("Erro ao confirmar entrega:", error);
            window.dispatchEvent(new CustomEvent('show-alert', { detail: 'Erro ao confirmar recebimento. Tente novamente.' }));
        } finally {
            setIsUpdatingStatus(false);
        }
    };

    const handleAddAllToCart = (dateOrders: Order[]) => {
        dateOrders.forEach(order => {
            (order.items || []).forEach(item => {
                const productId = item.productId || item.product?.id;
                const productName = item.productName || item.product?.name || item.name;
                const price = item.unitPrice || item.price || item.product?.price;
                const images = item.product?.images || [];

                if (productId && productName && price !== undefined) {
                    cartService.add({
                        id: productId,
                        name: productName,
                        price: price,
                        images: images
                    }, 1);

                    // Analytics: Evento CART_ADD
                    analyticsService.trackCartAdd(productId, 1, {
                        name: productName,
                        price: price,
                        reorder: true
                    });
                }
            });
        });
        window.dispatchEvent(new CustomEvent('show-alert', { detail: 'Produtos adicionados ao carrinho!' }));
    };

    if (!user) return null;

    // Filtrar pedidos pela busca
    const filteredOrders = orders.filter(order =>
        !searchTerm || (order.items || []).some(item =>
            (item.productName || item.product?.name || item.name || '').toLowerCase().includes(searchTerm.toLowerCase())
        )
    );

    // Agrupar pedidos por data
    const groupedOrders = filteredOrders.reduce((acc: Record<string, Order[]>, order) => {
        let dateObj;
        if (Array.isArray(order.createdAt)) {
            const [year, month, day, hour = 0, minute = 0, second = 0] = order.createdAt;
            dateObj = new Date(year, month - 1, day, hour, minute, second);
        } else {
            dateObj = new Date(order.createdAt);
        }
        
        const dateKey = !isNaN(dateObj.getTime())
            ? dateObj.toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' })
            : 'Data Indisponível';

        if (!acc[dateKey]) {
            acc[dateKey] = [];
        }
        acc[dateKey].push(order);
        return acc;
    }, {});

    return (
        <div className="w-full pb-12">
            <SEO title="Minhas Compras" description="Histórico de compras e avaliações." />

            {/* Review Modal */}
            {reviewItem && (
                <div className="fixed inset-0 z-[1000] bg-[#0f2A44]/60 flex items-center justify-center p-4 backdrop-blur-sm">
                    <div className="bg-[#F7F7F4] w-full max-w-xl rounded-sm shadow-2xl relative max-h-[90vh] overflow-y-auto">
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
                                        onError={(e: React.SyntheticEvent<HTMLImageElement, Event>) => {
                                            const target = e.target as HTMLImageElement;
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
                                    onClick={() => setConfirmingDelivery(null)}
                                    className="flex-1 py-4"
                                >
                                    Voltar
                                </Button>
                                <Button
                                    variant="gold"
                                    onClick={handleConfirmDelivery}
                                    isLoading={isUpdatingStatus}
                                    className="flex-1 py-4"
                                >
                                    Sim, Recebi
                                </Button>
                            </div>
                        </div>
                    </div>
                </div>
            )}

            <div className="max-w-5xl mx-auto px-4 pt-8">
                <div className="mb-10">
                    <h1 className="text-3xl font-playfair font-bold text-[var(--azul-profundo)] mb-2">Minhas Compras</h1>
                    <p className="text-gray-500 font-lato text-sm">Acompanhe seus pedidos e avalie seus produtos sagrados.</p>
                </div>

                {/* Busca e Filtros */}
                <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-6 mb-10 pb-6 border-b border-gray-100">
                    <div className="relative w-full md:w-1/2 lg:w-1/3 group">
                        <input
                            data-testid="orders-search-input"
                            type="text"
                            placeholder="Buscar por produto..."
                            value={searchTerm}
                            onChange={(e) => setSearchTerm(e.target.value)}
                            className="w-full pl-10 pr-4 py-3 bg-white border border-gray-200 rounded-sm text-sm font-lato focus:outline-none focus:border-[var(--azul-profundo)] focus:ring-1 focus:ring-[var(--azul-profundo)]/10 shadow-sm transition-all"
                        />
                        <Search className="absolute left-3 top-3.5 text-gray-300 group-focus-within:text-[var(--azul-profundo)]" size={18} />
                    </div>
                    <div className="flex items-center gap-2 px-3 py-1 bg-gray-50 rounded-sm border border-gray-100">
                        <Package size={14} className="text-[#C9A24D]" />
                        <span className="text-gray-400 text-[10px] uppercase font-bold tracking-widest">{filteredOrders.length} compras encontradas</span>
                    </div>
                </div>

                {loading ? (
                    <div className="flex flex-col items-center justify-center py-24 space-y-4">
                        <div className="w-12 h-12 border-4 border-gray-100 border-t-[var(--azul-profundo)] rounded-full animate-spin"></div>
                        <p className="text-xs uppercase tracking-widest text-gray-400 font-lato">Buscando histórico...</p>
                    </div>
                ) : filteredOrders.length === 0 ? (
                    <div className="text-center py-20 bg-white rounded-sm border border-gray-100 shadow-sm mt-4">
                        <div className="w-20 h-20 bg-gray-50 rounded-full flex items-center justify-center mx-auto mb-6 border border-gray-100 italic">
                            <Package className="text-gray-200" size={40} strokeWidth={1} />
                        </div>
                        <h3 className="font-playfair text-2xl text-[var(--azul-profundo)] mb-2">
                            {searchTerm ? 'Nenhuma compra encontrada' : 'Ainda sem compras por aqui'}
                        </h3>
                        <p className="font-lato text-gray-500 text-sm mb-8 max-w-xs mx-auto">
                            {searchTerm ? 'Tente buscar com outros termos mais genéricos.' : 'Seus pedidos aparecerão aqui assim que você concluir uma compra sagrada em nossa loja.'}
                        </p>
                        <Link to="/store">
                            <Button variant="gold" className="px-10 py-4 uppercase text-[10px] tracking-widest font-bold">
                                Explorar Loja
                            </Button>
                        </Link>
                    </div>
                ) : (
                    <div className="space-y-12">
                        {Object.entries(groupedOrders).map(([date, dateOrders]) => (
                            <div key={date} className="space-y-6">
                                <div className="flex items-center gap-4 mb-4">
                                    <div className="h-px bg-gray-200 flex-grow"></div>
                                    <h2 className="text-xs font-lato uppercase tracking-[0.2em] text-[#C9A24D] font-bold shrink-0">{date}</h2>
                                    <div className="h-px bg-gray-200 flex-grow"></div>
                                </div>

                                {dateOrders.map(order => (
                                    <div key={order.id} data-testid="order-card" className="bg-white rounded-sm shadow-sm border border-gray-100 overflow-hidden hover:shadow-md transition-shadow">
                                        {/* Cabeçalho do Card de Pedido */}
                                        <div className="px-6 py-4 bg-gray-50/50 border-b border-gray-100 flex flex-wrap items-center justify-between gap-4">
                                            <div className="flex items-center gap-4">
                                                <div className="flex flex-col">
                                                    <span className="text-[10px] uppercase tracking-widest text-gray-400 font-bold">Status</span>
                                                    <span data-testid="order-status" className={`text-[10px] font-bold uppercase tracking-widest px-2 py-0.5 rounded-sm ${
                                                        order.status === 'DELIVERED' ? 'bg-green-50 text-green-700 border border-green-100' :
                                                        order.status === 'CANCELED' ? 'bg-red-50 text-red-600 border border-red-100' :
                                                        order.status === 'SHIPPED' ? 'bg-indigo-50 text-indigo-600 border border-indigo-100' :
                                                        order.status === 'PAID' ? 'bg-blue-50 text-blue-600 border border-blue-100' : 'bg-yellow-50 text-yellow-700 border border-yellow-100'
                                                    }`}>
                                                        {order.status === 'DELIVERED' ? 'Entregue' :
                                                            order.status === 'SHIPPED' ? 'Enviado' :
                                                                order.status === 'PAID' ? 'Pago' : 
                                                                    order.status === 'CANCELED' ? 'Cancelado' : 'Pendente'}
                                                    </span>
                                                </div>
                                                <div className="w-px h-8 bg-gray-100 hidden sm:block"></div>
                                                <div className="flex flex-col">
                                                    <span className="text-[9px] uppercase tracking-widest text-[#C9A24D] font-bold mb-0.5">Total</span>
                                                    <span className="text-xs font-bold text-[var(--azul-profundo)]">
                                                        {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(order.totalAmount || order.total || 0)}
                                                    </span>
                                                </div>
                                            </div>

                                            <div className="flex items-center gap-3">
                                                {order.status === 'SHIPPED' && (
                                                    <button
                                                        data-testid="confirm-delivery-button"
                                                        onClick={() => setConfirmingDelivery(order)}
                                                        className="px-4 py-2 bg-[var(--azul-profundo)] text-white text-[10px] font-bold uppercase tracking-widest rounded-sm hover:bg-[#0a1e33] transition-all shadow-md active:scale-95"
                                                    >
                                                        Confirmar Recebimento
                                                    </button>
                                                )}
                                                <button
                                                    data-testid="order-details-link"
                                                    onClick={() => navigate(`/perfil/compras/${order.id}`)}
                                                    className="px-4 py-2 border border-[var(--azul-profundo)]/10 text-[var(--azul-profundo)] text-[10px] font-bold uppercase tracking-widest rounded-sm hover:bg-gray-50 transition-all flex items-center gap-2"
                                                >
                                                    Detalhes
                                                    <Zap size={12} className="text-[#C9A24D]" />
                                                </button>
                                            </div>
                                        </div>

                                        {/* Lista de Itens do Pedido */}
                                        <div className="divide-y divide-gray-50">
                                            {(order.items || []).map((item, idx) => {
                                                const productId = item.productId || item.product?.id || '';
                                                const productName = item.productName || item.product?.name || item.name || 'Produto';
                                                const isReviewed = reviewedItems.has(`${order.id}:${productId}`);

                                                return (
                                                    <div key={idx} className="p-6 flex flex-col sm:flex-row items-center justify-between gap-6 group/item">
                                                        <div className="flex items-center gap-6 flex-1 w-full">
                                                            <div className="w-24 h-24 shrink-0 border border-gray-100 rounded-sm p-2 flex items-center justify-center bg-white shadow-sm group-hover/item:border-[#C9A24D]/30 transition-colors">
                                                                <img
                                                                    src={getImageUrl(item.productImage || resolveMainMedia(item.product || { images: [] }))}
                                                                    alt={productName}
                                                                    onError={(e: React.SyntheticEvent<HTMLImageElement, Event>) => {
                                                                        const target = e.target as HTMLImageElement;
                                                                        target.src = '/images/default.webp';
                                                                    }}
                                                                    className="max-w-full max-h-full object-contain"
                                                                />
                                                            </div>
                                                            <div className="flex flex-col space-y-2">
                                                                <p className="text-sm text-[var(--azul-profundo)] font-bold font-playfair leading-tight group-hover/item:text-[#C9A24D] transition-colors">
                                                                    {productName}
                                                                </p>
                                                                <div className="flex items-center gap-3">
                                                                    <span className="text-[10px] uppercase tracking-widest text-[#C9A24D] font-bold">{item.quantity}x</span>
                                                                    <span className="w-1 h-1 bg-gray-200 rounded-full"></span>
                                                                    <span className="text-[11px] text-gray-500 font-lato">
                                                                        {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(item.unitPrice || item.price || 0)}
                                                                    </span>
                                                                    <span className="w-1 h-1 bg-gray-200 rounded-full"></span>
                                                                    <span className="text-[11px] text-[var(--azul-profundo)] font-bold">
                                                                        {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(item.subtotal || ((item.unitPrice || item.price || 0) * item.quantity))}
                                                                    </span>
                                                                </div>
                                                            </div>
                                                        </div>

                                                        {order.status === 'DELIVERED' && (
                                                            <div className="w-full sm:w-auto shrink-0">
                                                                {isReviewed ? (
                                                                    <div className="flex items-center gap-2 text-green-700 bg-green-50 px-4 py-2 rounded-sm border border-green-100 shadow-sm">
                                                                        <Star size={14} className="fill-current" />
                                                                        <span className="text-[9px] font-bold uppercase tracking-widest">Avaliado</span>
                                                                    </div>
                                                                ) : (
                                                                    <button
                                                                        onClick={() => {
                                                                            if (productId && productName) {
                                                                                setReviewItem({
                                                                                    productId,
                                                                                    orderId: order.id,
                                                                                    productName,
                                                                                    images: item.productImage ? [item.productImage] : (item.product?.images || [])
                                                                                });
                                                                            }
                                                                        }}
                                                                        className="w-full sm:w-auto px-5 py-3 border border-[#C9A24D] text-[#C9A24D] text-[10px] font-bold uppercase tracking-widest rounded-sm hover:bg-[#C9A24D] hover:text-white transition-all flex items-center justify-center gap-2 shadow-sm"
                                                                    >
                                                                        <MessageCircle size={14} />
                                                                        Avaliar Sagrado
                                                                    </button>
                                                                )}
                                                            </div>
                                                        )}
                                                    </div>
                                                );
                                            })}
                                        </div>
                                    </div>
                                ))}
                            </div>
                        ))}
                    </div>
                )}
            </div>
        </div>
    );
};

export default OrdersPage;
