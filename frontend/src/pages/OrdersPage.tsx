import React, { useState, useEffect } from 'react';
import { Link, useNavigate, useOutletContext } from 'react-router-dom';
import { Search, Zap, MessageCircle, Star, Package, X } from 'lucide-react';
import SEO from '../components/SEO';
import ReviewForm from '../components/ReviewForm';
import Button from '../components/ui/Button';
import api from '../services/api';
import { cartService } from '../services/cartService';
import { getImageUrl } from '../utils/imageUtils';
import { User, Order } from '../types';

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
        api.get(`/reviews/user/${userId}`)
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
        const dateKey = new Date(order.createdAt).toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' });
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
                                        src={getImageUrl(reviewItem.images?.[0] || '')}
                                        alt={reviewItem.productName}
                                        onError={(e: React.SyntheticEvent<HTMLImageElement, Event>) => {
                                            const target = e.target as HTMLImageElement;
                                            target.src = '/images/default.png';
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
                <h1 className="text-2xl font-bold text-gray-800 mb-6">Compras</h1>

                {/* Busca */}
                <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-4 mb-6">
                    <div className="relative w-full md:w-1/2 lg:w-1/3">
                        <input
                            type="text"
                            placeholder="Busque por produto..."
                            value={searchTerm}
                            onChange={(e) => setSearchTerm(e.target.value)}
                            className="w-full pl-10 pr-4 py-2 bg-white border border-gray-300 rounded-full text-sm focus:outline-none focus:border-blue-500 shadow-sm"
                        />
                        <Search className="absolute left-3 top-2.5 text-gray-400" size={18} />
                    </div>
                    <span className="text-gray-400 text-sm">{filteredOrders.length} compras</span>
                </div>

                {loading ? (
                    <div className="flex justify-center py-20">
                        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-500"></div>
                    </div>
                ) : filteredOrders.length === 0 ? (
                    <div className="text-center py-20 bg-white rounded-md border border-gray-200 shadow-sm mt-4">
                        <Package className="mx-auto text-gray-300 mb-4" size={48} strokeWidth={1.5} />
                        <h3 className="text-lg font-semibold text-gray-700 mb-2">
                            {searchTerm ? 'Nenhuma compra encontrada' : 'Você ainda não fez compras'}
                        </h3>
                        <p className="text-gray-500 text-sm mb-6">
                            {searchTerm ? 'Tente buscar com outros termos.' : 'Seus pedidos aparecerão aqui assim que você concluir uma compra.'}
                        </p>
                        <Link to="/store" className="bg-blue-500 text-white px-6 py-2.5 rounded text-sm font-semibold hover:bg-blue-600 transition-colors">
                            Ir para a loja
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
                                    <div key={order.id} className="bg-white rounded-sm shadow-sm border border-gray-100 overflow-hidden hover:shadow-md transition-shadow">
                                        {/* Cabeçalho do Card de Pedido */}
                                        <div className="px-6 py-4 bg-gray-50/50 border-b border-gray-100 flex flex-wrap items-center justify-between gap-4">
                                            <div className="flex items-center gap-4">
                                                <div className="flex flex-col">
                                                    <span className="text-[10px] uppercase tracking-widest text-gray-400 font-bold">Status</span>
                                                    <span className={`text-sm font-bold ${
                                                        order.status === 'DELIVERED' ? 'text-green-600' :
                                                        order.status === 'CANCELED' ? 'text-red-500' :
                                                        order.status === 'SHIPPED' ? 'text-indigo-500' :
                                                        order.status === 'PAID' ? 'text-blue-500' : 'text-yellow-600'
                                                    }`}>
                                                        {order.status === 'DELIVERED' ? 'Entregue' :
                                                            order.status === 'SHIPPED' ? 'Enviado' :
                                                                order.status === 'PAID' ? 'Pago' : 
                                                                    order.status === 'CANCELED' ? 'Cancelado' : 'Pendente'}
                                                    </span>
                                                </div>
                                                <div className="w-px h-8 bg-gray-200 hidden sm:block"></div>
                                                <div className="flex flex-col">
                                                    <span className="text-[10px] uppercase tracking-widest text-gray-400 font-bold">Pedido No</span>
                                                    <span className="text-sm font-lato text-[var(--azul-profundo)]">#{order.id.split('-')[0].toUpperCase()}</span>
                                                </div>
                                            </div>

                                            <div className="flex items-center gap-3">
                                                {order.status === 'SHIPPED' && (
                                                    <button
                                                        onClick={() => setConfirmingDelivery(order)}
                                                        className="px-4 py-2 bg-green-600 text-white text-[11px] font-bold uppercase tracking-widest rounded-sm hover:bg-green-700 transition-colors shadow-sm"
                                                    >
                                                        Confirmar Recebimento
                                                    </button>
                                                )}
                                                <button
                                                    onClick={() => navigate(`/perfil/compras/${order.id}`)}
                                                    className="px-4 py-2 border border-[var(--azul-profundo)]/20 text-[var(--azul-profundo)] text-[11px] font-bold uppercase tracking-widest rounded-sm hover:bg-[var(--azul-profundo)] hover:text-white transition-all"
                                                >
                                                    Ver detalhes do pedido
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
                                                    <div key={idx} className="p-6 flex flex-col sm:flex-row items-center justify-between gap-6">
                                                        <div className="flex items-center gap-4 flex-1 w-full">
                                                            <div className="w-20 h-20 shrink-0 border border-gray-100 rounded-sm p-1 flex items-center justify-center bg-white">
                                                                <img
                                                                    src={getImageUrl(item.productImage || (item.product?.images?.[0]) || '')}
                                                                    alt={productName}
                                                                    onError={(e: React.SyntheticEvent<HTMLImageElement, Event>) => {
                                                                        const target = e.target as HTMLImageElement;
                                                                        target.src = '/images/default.png';
                                                                    }}
                                                                    className="max-w-full max-h-full object-contain"
                                                                />
                                                            </div>
                                                            <div className="flex flex-col space-y-1">
                                                                <p className="text-sm text-[var(--azul-profundo)] font-medium line-clamp-2 leading-tight">
                                                                    {productName}
                                                                </p>
                                                                <span className="text-xs text-gray-400 font-lato">
                                                                    Qtd: {item.quantity} · Preço Unit: {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(item.unitPrice || item.price || 0)}
                                                                </span>
                                                            </div>
                                                        </div>

                                                        {order.status === 'DELIVERED' && (
                                                            <div className="w-full sm:w-auto shrink-0">
                                                                {isReviewed ? (
                                                                    <div className="flex items-center gap-2 text-green-600 bg-green-50 px-3 py-1.5 rounded-full border border-green-100">
                                                                        <Star size={14} className="fill-current" />
                                                                        <span className="text-[10px] font-bold uppercase tracking-widest">Produto Avaliado</span>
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
                                                                        className="w-full sm:w-auto px-4 py-2 border-2 border-[#C9A24D] text-[#C9A24D] text-[10px] font-bold uppercase tracking-widest rounded-sm hover:bg-[#C9A24D] hover:text-white transition-all flex items-center justify-center gap-2"
                                                                    >
                                                                        <MessageCircle size={14} />
                                                                        Avaliar Produto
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
