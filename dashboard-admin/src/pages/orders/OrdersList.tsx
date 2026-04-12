import React, { useEffect, useState } from 'react';
import {
  Search,
  Truck,
  Eye, FileText, Package, Ban, CheckCircle
} from 'lucide-react';
import { OrderService } from '../../services/OrderService';
import type { Order } from '../../types/order';
import BaseModal from '../../components/ui/BaseModal';
import Button from '../../components/ui/Button';
import { useToast } from '../../context/ToastContext';
import Skeleton from '../../components/ui/Skeleton';
import OrderDetailModal from './OrderDetailModal';
import { MobileCard, MobileCardItem } from '../../components/ui/MobileCard';

const formatPrice = (amount: number) => {
    return new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(amount);
};

const formatDate = (dateString: string) => {
    return new Date(dateString).toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' });
};

const StatusBadge = ({ status }: { status: Order['status'] }) => {
    let bgColor = 'bg-slate-100';
    let textColor = 'text-slate-700';
    let text = status as string;

    switch (status) {
        case 'PAID':
            bgColor = 'bg-emerald-100';
            textColor = 'text-emerald-700';
            text = 'Pago';
            break;
        case 'PENDING':
            bgColor = 'bg-amber-100';
            textColor = 'text-amber-700';
            text = 'Pendente';
            break;
        case 'CANCELED':
            bgColor = 'bg-rose-100';
            textColor = 'text-rose-700';
            text = 'Cancelado';
            break;
        case 'SHIPPED':
            bgColor = 'bg-sky-100';
            textColor = 'text-sky-700';
            text = 'Enviado';
            break;
        case 'DELIVERED':
            bgColor = 'bg-violet-100';
            textColor = 'text-violet-700';
            text = 'Entregue';
            break;
    }

    return (
        <span className={`px-2.5 py-1 rounded-full text-[10px] font-black uppercase tracking-tighter ${bgColor} ${textColor}`}>
            {text}
        </span>
    );
};

export function OrdersPage() {
    const [orders, setOrders] = useState<Order[]>([]);
    const [isLoading, setIsLoading] = useState(true);
    const [cancelModalOpen, setCancelModalOpen] = useState(false);
    const [selectedOrderId, setSelectedOrderId] = useState<string | null>(null);
    const [cancelReason, setCancelReason] = useState('');
    const [searchTerm, setSearchTerm] = useState('');
    const { addToast } = useToast();
    const [isCanceling, setIsCanceling] = useState(false);
    const [isDetailModalOpen, setIsDetailModalOpen] = useState(false);
    const [selectedOrder, setSelectedOrder] = useState<Order | null>(null);

    useEffect(() => {
        loadOrders();
    }, []);

    const loadOrders = async () => {
        try {
            setIsLoading(true);
            const data = await OrderService.getAll();
            setOrders(data);
        } catch (error) {
            console.error('Erro ao carregar pedidos', error);
        } finally {
            setIsLoading(false);
        }
    };

    const handleCancelClick = (e: React.MouseEvent, id: string) => {
        e.stopPropagation();
        setSelectedOrderId(id);
        setCancelReason('');
        setCancelModalOpen(true);
    };

    const handleOrderDetail = (order: Order) => {
        setSelectedOrder(order);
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
            addToast('Pedido marcado como enviado!', 'success');
        } catch (error) {
            console.error('Erro ao enviar pedido', error);
            addToast('Não foi possível marcar o pedido como enviado. Tente novamente.', 'error');
        }
    };

    const handleDeliveredClick = async (e: React.MouseEvent, id: string) => {
        e.stopPropagation();
        if (!confirm('Deseja marcar como ENTREGUE?')) return;
        try {
            await OrderService.delivered(id);
            setOrders(orders.map(o => o.id === id ? { ...o, status: 'DELIVERED' } : o));
            addToast('Pedido entregue com sucesso!', 'success');
        } catch (error) {
            console.error('Erro ao finalizar pedido', error);
            addToast('Não foi possível finalizar o pedido. Tente novamente.', 'error');
        }
    };

    const filteredOrders = orders.filter(order =>
        order.id.toLowerCase().includes(searchTerm.toLowerCase()) ||
        order.customerName.toLowerCase().includes(searchTerm.toLowerCase())
    );

    return (
        <div className="space-y-6">
            <div className="flex justify-between items-center px-4 md:px-0">
                <div>
                    <h1 className="text-2xl font-bold text-gray-800">Pedidos</h1>
                    <p className="text-gray-500">Gerencie os pedidos da loja</p>
                </div>
            </div>

            <div className="bg-white p-4 rounded-xl shadow-sm border border-gray-100 mx-4 md:mx-0">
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

            {/* Orders Table - Desktop */}
            <div className="hidden md:block bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden">
                <div className="overflow-x-auto">
                    <table className="w-full text-left">
                        <thead className="bg-gray-50 text-[10px] uppercase tracking-wider text-gray-500 font-bold">
                            <tr>
                                <th className="p-4">Pedido</th>
                                <th className="p-4">Cliente</th>
                                <th className="p-4">Total</th>
                                <th className="p-4 text-center">Status</th>
                                <th className="p-4 text-center">Docs</th>
                                <th className="p-4 text-center">Data</th>
                                <th className="p-4 text-right">Ações</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-100">
                            {isLoading ? (
                                [...Array(5)].map((_, i) => (
                                    <tr key={i}>
                                        <td className="p-4"><Skeleton className="h-4 w-24" /></td>
                                        <td className="p-4"><Skeleton className="h-4 w-32" /></td>
                                        <td className="p-4"><Skeleton className="h-4 w-16" /></td>
                                        <td className="p-4"><Skeleton className="h-6 w-20" /></td>
                                        <td className="p-4"><Skeleton className="h-4 w-12" /></td>
                                        <td className="p-4"><Skeleton className="h-4 w-24" /></td>
                                        <td className="p-4 text-right flex justify-end gap-2">
                                            <Skeleton className="h-8 w-12" />
                                            <Skeleton className="h-8 w-12" />
                                        </td>
                                    </tr>
                                ))
                            ) : filteredOrders.length === 0 ? (
                                <tr>
                                    <td colSpan={7} className="p-12 text-center text-gray-400">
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
                                        className="hover:bg-gray-50 transition cursor-pointer group"
                                    >
                                        <td className="p-4">
                                            <p className="font-mono text-xs text-indigo-600 font-bold">#{order.id.slice(0, 8)}</p>
                                        </td>
                                        <td className="p-4 font-medium text-gray-800 truncate max-w-[150px] lg:max-w-[200px]" title={order.customerName}>
                                            {order.customerName}
                                        </td>
                                        <td className="p-4 font-bold text-gray-800">
                                            {formatPrice((order.totalAmount || 0) + (order.shippingCost || 0) - (order.discount || 0))}
                                        </td>
                                        <td className="p-4 text-center">
                                            <StatusBadge status={order.status} />
                                        </td>
                                        <td className="p-4">
                                            <div className="flex justify-center gap-2">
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
                                                        className="p-1.5 bg-emerald-50 text-emerald-600 rounded-lg hover:bg-emerald-100 transition"
                                                        title="Nota Fiscal (NFe)"
                                                        onClick={(e) => e.stopPropagation()}
                                                    >
                                                        <FileText size={16} />
                                                    </a>
                                                )}
                                                {!order.labelUrlMe && !order.invoiceUrl && <span className="text-gray-300 text-xs">-</span>}
                                            </div>
                                        </td>
                                        <td className="p-4 text-sm text-gray-500 text-center">
                                            {formatDate(order.createdAt)}
                                        </td>
                                        <td className="p-4 text-right">
                                            <div className="flex justify-end gap-2 opacity-0 group-hover:opacity-100 transition-opacity">
                                                {order.status === 'PENDING' && (
                                                    <button
                                                        onClick={(e) => handleApproveClick(e, order.id)}
                                                        className="p-1.5 text-emerald-600 hover:bg-emerald-50 rounded"
                                                        title="Aprovar Pedido"
                                                    >
                                                        <CheckCircle size={18} />
                                                    </button>
                                                )}
                                                {order.status === 'PAID' && (
                                                    <button
                                                        onClick={(e) => handleShipClick(e, order.id)}
                                                        className="p-1.5 text-blue-600 hover:bg-blue-50 rounded"
                                                        title="Marcar como Enviado"
                                                    >
                                                        <Truck size={18} />
                                                    </button>
                                                )}
                                                {order.status === 'SHIPPED' && (
                                                    <button
                                                        onClick={(e) => handleDeliveredClick(e, order.id)}
                                                        className="p-1.5 text-violet-600 hover:bg-violet-50 rounded"
                                                        title="Finalizar Pedido"
                                                    >
                                                        <CheckCircle size={18} />
                                                    </button>
                                                )}
                                                {order.status !== 'CANCELED' && (
                                                    <button
                                                        onClick={(e) => handleCancelClick(e, order.id)}
                                                        className="p-1.5 text-rose-500 hover:bg-rose-50 rounded"
                                                        title="Cancelar Pedido"
                                                    >
                                                        <Ban size={18} />
                                                    </button>
                                                )}
                                            </div>
                                        </td>
                                    </tr>
                                ))
                            )}
                        </tbody>
                    </table>
                </div>
            </div>

            {/* Mobile Cards - Mobile only */}
            <div className="md:hidden space-y-4 px-4 pb-20">
                {isLoading ? (
                    [...Array(3)].map((_, i) => (
                        <div key={i} className="h-40 bg-gray-100 rounded-xl animate-pulse" />
                    ))
                ) : filteredOrders.length === 0 ? (
                    <div className="text-center py-10 text-gray-400 font-medium">
                        Nenhum pedido encontrado.
                    </div>
                ) : (
                    filteredOrders.map((order) => (
                        <MobileCard
                            key={order.id}
                            title={`#${order.id.slice(0, 8)}`}
                            subtitle={formatDate(order.createdAt)}
                            status={<StatusBadge status={order.status} />}
                            icon={<Package size={18} />}
                            onClick={() => handleOrderDetail(order)}
                            actions={
                                <div className="flex items-center justify-between w-full">
                                    <span className="text-sm font-bold text-gray-800">
                                        {formatPrice((order.totalAmount || 0) + (order.shippingCost || 0) - (order.discount || 0))}
                                    </span>
                                    <div className="flex gap-2">
                                        <button 
                                            onClick={(e) => { e.stopPropagation(); handleOrderDetail(order); }}
                                            className="px-3 py-1.5 bg-indigo-50 text-indigo-600 rounded-lg text-xs font-bold flex items-center gap-1"
                                        >
                                            Ver <Eye size={14} />
                                        </button>
                                        {order.status === 'PENDING' && (
                                            <button 
                                                onClick={(e) => handleApproveClick(e, order.id)}
                                                className="p-1.5 bg-emerald-50 text-emerald-600 rounded-lg"
                                            >
                                                <CheckCircle size={16} />
                                            </button>
                                        )}
                                    </div>
                                </div>
                            }
                        >
                            <div className="grid grid-cols-2 gap-x-4 gap-y-1">
                                <MobileCardItem label="Cliente" value={order.customerName} />
                                <MobileCardItem label="Envio" value={order.shippingCost > 0 ? formatPrice(order.shippingCost) : 'Grátis'} />
                            </div>
                        </MobileCard>
                    ))
                )}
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
                            className="flex-1 bg-red-600 hover:bg-red-700 font-bold"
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
                order={selectedOrder}
            />
        </div>
    );
}
