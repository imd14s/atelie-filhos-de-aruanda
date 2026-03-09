import { useEffect, useState } from 'react';
import { OrderService } from '../../services/OrderService';
import type { Order } from '../../types/order';
import { Ban, CheckCircle, Truck, Package, Search, FileText } from 'lucide-react';
import BaseModal from '../../components/ui/BaseModal';
import Button from '../../components/ui/Button';
import { useToast } from '../../context/ToastContext';
import Skeleton from '../../components/ui/Skeleton';
import OrderDetailModal from './OrderDetailModal';

export function OrdersPage() {
    const [orders, setOrders] = useState<Order[]>([]);
    const [loading, setLoading] = useState(true);
    const [cancelModalOpen, setCancelModalOpen] = useState(false);
    const [selectedOrderId, setSelectedOrderId] = useState<string | null>(null);
    const [cancelReason, setCancelReason] = useState('');
    const [searchTerm, setSearchTerm] = useState('');
    const { addToast } = useToast();
    const [isCanceling, setIsCanceling] = useState(false);
    const [isDetailModalOpen, setIsDetailModalOpen] = useState(false);
    const [viewingOrder, setViewingOrder] = useState<Order | null>(null);

    useEffect(() => {
        loadOrders();
    }, []);

    const loadOrders = async () => {
        try {
            setLoading(true);
            const data = await OrderService.getAll();
            setOrders(data);
        } catch (error) {
            console.error('Erro ao carregar pedidos', error);
        } finally {
            setLoading(false);
        }
    };

    const handleCancelClick = (e: React.MouseEvent, id: string) => {
        e.stopPropagation();
        setSelectedOrderId(id);
        setCancelReason('');
        setCancelModalOpen(true);
    };

    const handleOrderDetail = (order: Order) => {
        setViewingOrder(order);
        setIsDetailModalOpen(true);
    };

    const confirmCancel = async () => {
        if (!selectedOrderId) return;
        try {
            setIsCanceling(true);
            await OrderService.cancel(selectedOrderId, cancelReason);
            setOrders(orders.map(o => o.id === selectedOrderId ? { ...o, status: 'CANCELED', cancelReason } : o));
            addToast('Pedido cancelado com sucesso.', 'success');
            setCancelModalOpen(false);
        } catch (error) {
            console.error('Erro ao cancelar pedido', error);
            addToast('Não foi possível cancelar o pedido. Tente novamente.', 'error');
        } finally {
            setIsCanceling(false);
        }
    };

    const handleApproveClick = async (e: React.MouseEvent, id: string) => {
        e.stopPropagation();
        try {
            await OrderService.approve(id);
            setOrders(orders.map(o => o.id === id ? { ...o, status: 'PAID' } : o));
            addToast('Pedido aprovado!', 'success');
        } catch (error) {
            console.error('Erro ao aprovar pedido', error);
            addToast('Não foi possível aprovar o pedido.', 'error');
        }
    };

    const handleShipClick = async (e: React.MouseEvent, id: string) => {
        e.stopPropagation();
        if (!confirm('Confirma o envio deste pedido?')) return;
        try {
            await OrderService.ship(id);
            setOrders(orders.map(o => o.id === id ? { ...o, status: 'SHIPPED' } : o));
        } catch (error) {
            console.error('Erro ao enviar pedido', error);
            alert('Não foi possível marcar o pedido como enviado. Tente novamente.');
        }
    };

    const filteredOrders = orders.filter(order =>
        order.id.toLowerCase().includes(searchTerm.toLowerCase()) ||
        order.customerName.toLowerCase().includes(searchTerm.toLowerCase())
    );

    return (
        <div className="space-y-6">
            <div className="flex justify-between items-center">
                <div>
                    <h1 className="text-2xl font-bold text-gray-800">Pedidos</h1>
                    <p className="text-gray-500">Gerencie os pedidos da loja</p>
                </div>
            </div>

            <div className="bg-white p-4 rounded-xl shadow-sm border border-gray-100">
                <div className="relative max-w-md">
                    <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={18} />
                    <input
                        type="text"
                        placeholder="Buscar por ID ou nome do cliente..."
                        className="w-full pl-10 pr-4 py-2 border rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
                        value={searchTerm}
                        onChange={(e) => setSearchTerm(e.target.value)}
                    />
                </div>
            </div>

            <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
                <div className="overflow-x-auto">
                    <table className="w-full text-left min-w-[600px]">
                        <thead className="bg-gray-50 border-b">
                            <tr>
                                <th className="p-4 text-xs font-bold text-gray-400 uppercase tracking-wider">ID</th>
                                <th className="p-4 text-xs font-bold text-gray-400 uppercase tracking-wider">Cliente</th>
                                <th className="p-4 text-xs font-bold text-gray-400 uppercase tracking-wider">Total</th>
                                <th className="p-4 text-xs font-bold text-gray-400 uppercase tracking-wider">Status</th>
                                <th className="p-4 text-xs font-bold text-gray-400 uppercase tracking-wider">Documentos</th>
                                <th className="p-4 text-xs font-bold text-gray-400 uppercase tracking-wider">Data</th>
                                <th className="p-4 text-xs font-bold text-gray-400 uppercase tracking-wider text-right">Ações</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-100">
                            {loading ? (
                                [...Array(5)].map((_, i) => (
                                    <tr key={i}>
                                        <td className="p-4"><Skeleton className="h-4 w-24" variant="text" /></td>
                                        <td className="p-4"><Skeleton className="h-4 w-32" variant="text" /></td>
                                        <td className="p-4"><Skeleton className="h-4 w-16" variant="text" /></td>
                                        <td className="p-4"><Skeleton className="h-6 w-20" variant="rect" /></td>
                                        <td className="p-4"><Skeleton className="h-4 w-24" variant="text" /></td>
                                        <td className="p-4 text-right flex justify-end gap-2">
                                            <Skeleton className="h-6 w-12" variant="rect" />
                                            <Skeleton className="h-6 w-12" variant="rect" />
                                        </td>
                                    </tr>
                                ))
                            ) : filteredOrders.length === 0 ? (
                                <tr>
                                    <td colSpan={6} className="p-12 text-center text-gray-400">
                                        <div className="flex flex-col items-center gap-2">
                                            <Package size={48} className="text-gray-200" />
                                            <p>Nenhum pedido encontrado.</p>
                                        </div>
                                    </td>
                                </tr>
                            ) : (
                                filteredOrders.map((order) => (
                                    <tr
                                        key={order.id}
                                        onClick={() => handleOrderDetail(order)}
                                        className="hover:bg-gray-50 transition cursor-pointer"
                                    >
                                        <td className="p-4 font-mono text-xs text-gray-500">#{order.id}</td>
                                        <td className="p-4 font-medium text-gray-800">{order.customerName}</td>
                                        <td className="p-4 text-gray-600">
                                            {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format((order.totalAmount || 0) + (order.shippingCost || 0) - (order.discount || 0))}
                                        </td>
                                        <td className="p-4">
                                            <span className={`px-2.5 py-1 rounded-full text-[10px] font-black uppercase tracking-tighter ${order.status === 'PAID' ? 'bg-emerald-100 text-emerald-700' :
                                                order.status === 'PENDING' ? 'bg-amber-100 text-amber-700' :
                                                    order.status === 'CANCELED' ? 'bg-rose-100 text-rose-700' :
                                                        order.status === 'SHIPPED' ? 'bg-sky-100 text-sky-700' :
                                                            order.status === 'DELIVERED' ? 'bg-violet-100 text-violet-700' :
                                                                'bg-slate-100 text-slate-700'
                                                }`}>
                                                {order.status === 'PAID' ? 'Pago' :
                                                    order.status === 'PENDING' ? 'Pendente' :
                                                        order.status === 'CANCELED' ? 'Cancelado' :
                                                            order.status === 'SHIPPED' ? 'Enviado' :
                                                                order.status === 'DELIVERED' ? 'Entregue' :
                                                                    order.status}
                                            </span>
                                        </td>
                                        <td className="p-4">
                                            <div className="flex gap-2">
                                                {order.labelUrlMe && (
                                                    <a
                                                        href={order.labelUrlMe}
                                                        target="_blank"
                                                        rel="noreferrer"
                                                        className="p-1.5 bg-blue-50 text-blue-600 rounded-lg hover:bg-blue-100 transition"
                                                        title="Etiqueta Mejor Envio"
                                                        onClick={(e) => e.stopPropagation()}
                                                    >
                                                        <Truck size={16} />
                                                    </a>
                                                )}
                                                {order.invoiceUrl && (
                                                    <a
                                                        href={order.invoiceUrl}
                                                        target="_blank"
                                                        rel="noreferrer"
                                                        className="p-1.5 bg-green-50 text-green-600 rounded-lg hover:bg-green-100 transition"
                                                        title="Nota Fiscal (NFe)"
                                                        onClick={(e) => e.stopPropagation()}
                                                    >
                                                        <FileText size={16} />
                                                    </a>
                                                )}
                                                {!order.labelUrlMe && !order.invoiceUrl && <span className="text-gray-300 text-xs">-</span>}
                                            </div>
                                        </td>
                                        <td className="p-4 text-sm text-gray-500">
                                            {new Date(order.createdAt).toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' })}
                                        </td>
                                        <td className="p-4 text-right flex justify-end gap-2">
                                            {order.status === 'PENDING' && (
                                                <button
                                                    onClick={(e) => handleApproveClick(e, order.id)}
                                                    className="text-indigo-600 hover:text-indigo-800 transition flex items-center gap-1"
                                                    title="Aprovar Pedido"
                                                >
                                                    <CheckCircle size={18} />
                                                    <span className="text-xs font-semibold">Aprovar</span>
                                                </button>
                                            )}
                                            {order.status === 'PAID' && (
                                                <button
                                                    onClick={(e) => handleShipClick(e, order.id)}
                                                    className="text-blue-600 hover:text-blue-800 transition flex items-center gap-1"
                                                    title="Marcar como Enviado"
                                                >
                                                    <Truck size={18} />
                                                    <span className="text-xs font-semibold">Enviar</span>
                                                </button>
                                            )}
                                            {order.status === 'SHIPPED' && (
                                                <button
                                                    onClick={async (e) => {
                                                        e.stopPropagation();
                                                        if (!confirm('Deseja marcar como ENTREGUE?')) return;
                                                        try {
                                                            await OrderService.delivered(order.id);
                                                            setOrders(orders.map(o => o.id === order.id ? { ...o, status: 'DELIVERED' } : o));
                                                        } catch {
                                                            alert('Não foi possível finalizar o pedido. Tente novamente.');
                                                        }
                                                    }}
                                                    className="text-green-600 hover:text-green-800 transition flex items-center gap-1"
                                                    title="Finalizar Pedido"
                                                >
                                                    <CheckCircle size={18} />
                                                    <span className="text-xs font-semibold">Finalizar</span>
                                                </button>
                                            )}
                                            {order.status !== 'CANCELED' && (
                                                <button
                                                    onClick={(e) => handleCancelClick(e, order.id)}
                                                    className="text-red-500 hover:text-red-700 transition flex items-center gap-1"
                                                    title="Cancelar Pedido"
                                                >
                                                    <Ban size={18} />
                                                    <span className="text-xs font-semibold">Cancelar</span>
                                                </button>
                                            )}
                                        </td>
                                    </tr>
                                ))
                            )}
                        </tbody>
                    </table>
                </div>
            </div>

            {/* Cancel Modal */}
            <BaseModal
                isOpen={cancelModalOpen}
                onClose={() => setCancelModalOpen(false)}
                title="Cancelar Pedido"
            >
                <div>
                    <p className="text-sm text-gray-600 mb-4">Informe o motivo do cancelamento:</p>
                    <textarea
                        className="w-full border rounded-lg p-3 mb-4 focus:ring-2 focus:ring-red-500 outline-none"
                        rows={3}
                        placeholder="Ex: Produto fora de estoque, desistência..."
                        value={cancelReason}
                        onChange={(e) => setCancelReason(e.target.value)}
                    />
                    <div className="flex gap-3">
                        <Button
                            onClick={() => setCancelModalOpen(false)}
                            variant="secondary"
                            className="flex-1"
                        >
                            Voltar
                        </Button>
                        <Button
                            onClick={confirmCancel}
                            isLoading={isCanceling}
                            variant="primary"
                            className="flex-1 bg-red-600 hover:bg-red-700"
                        >
                            Confirmar Cancelamento
                        </Button>
                    </div>
                </div>
            </BaseModal>

            {/* Order Detail Modal */}
            <OrderDetailModal
                isOpen={isDetailModalOpen}
                onClose={() => {
                    setIsDetailModalOpen(false);
                    loadOrders();
                }}
                order={viewingOrder}
            />
        </div>
    );
}
