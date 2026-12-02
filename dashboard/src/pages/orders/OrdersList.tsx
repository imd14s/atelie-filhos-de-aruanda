import React, { useEffect, useState } from 'react';
import {
  Search,
  Truck,
  Eye, Package, Ban, CheckCircle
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

/** Total base do pedido (produtos + frete − desconto), sem juros. */
const baseTotal = (order: Order) =>
    order.finalTotal ?? ((order.totalAmount || 0) + (order.shippingCost || 0) - (order.discount || 0));

/**
 * Valor efetivamente cobrado: usa o paidAmount do provedor (já com juros de
 * parcelamento, quando houve) e cai no total base se ainda não houver liquidação
 * (ex.: PIX pendente / pedidos legados).
 */
const chargedTotal = (order: Order) => order.paidAmount ?? baseTotal(order);

/** true quando o cobrado supera o base — houve juros de parcelamento. */
const wasChargedWithInterest = (order: Order) => chargedTotal(order) - baseTotal(order) > 0.009;

const formatDate = (dateString: string) => {
    return new Date(dateString).toLocaleDateString('pt-BR', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' });
};

const statusLabels: Record<string, string> = {
  PENDING: 'Pendente',
  PAID: 'Pago',
  SHIPPED: 'Enviado',
  DELIVERED: 'Entregue',
  CANCELED: 'Cancelado',
  OUT_FOR_DELIVERY: 'Saiu para entrega'
};

const StatusBadge = ({ status }: { status: Order['status'] }) => {
  let bgColor = 'bg-slate-100';
  let textColor = 'text-slate-700';
  const text = statusLabels[status] || status;

  switch (status) {
    case 'PAID':
      bgColor = 'bg-emerald-100';
      textColor = 'text-emerald-700';
      break;
    case 'PENDING':
      bgColor = 'bg-amber-100';
      textColor = 'text-amber-700';
      break;
    case 'CANCELED':
      bgColor = 'bg-rose-100';
      textColor = 'text-rose-700';
      break;
    case 'SHIPPED':
      bgColor = 'bg-sky-100';
      textColor = 'text-sky-700';
      break;
    case 'DELIVERED':
      bgColor = 'bg-violet-100';
      textColor = 'text-violet-700';
      break;
    case 'OUT_FOR_DELIVERY':
      bgColor = 'bg-blue-100';
      textColor = 'text-blue-700';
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
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [dateFilter, setDateFilter] = useState<string>('');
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
    console.error('Error loading orders', error);
  } finally {
    setIsLoading(false);
  }
};

    const handleCancelClick = (event: React.MouseEvent, id: string) => {
        event.stopPropagation();
        setSelectedOrderId(id);
        setCancelReason('');
        setCancelModalOpen(true);
    };

    const handleOrderDetail = async (order: Order) => {
        try {
            const fullOrder = await OrderService.getById(order.id);
            setSelectedOrder(fullOrder);
            setIsDetailModalOpen(true);
        } catch (error) {
            console.error('Error fetching order details', error);
            addToast('Erro ao carregar detalhes do pedido.', 'error');
        }
    };

const confirmCancel = async () => {
  if (!selectedOrderId) return;
  try {
    setIsCanceling(true);
    await OrderService.cancel(selectedOrderId, cancelReason);
    setOrders(orders.map(_order => _order.id === selectedOrderId ? { ..._order, status: 'CANCELED', cancelReason } : _order));
    addToast('Order canceled successfully.', 'success');
    setCancelModalOpen(false);
  } catch (error) {
    console.error('Error canceling order', error);
    addToast('Could not cancel order. Please try again.', 'error');
  } finally {
    setIsCanceling(false);
  }
};

const handleApproveClick = async (event: React.MouseEvent, id: string) => {
  event.stopPropagation();
  try {
    await OrderService.approve(id);
    setOrders(orders.map(_order => _order.id === id ? { ..._order, status: 'PAID' } : _order));
    addToast('Pedido aprovado com sucesso!', 'success');
  } catch (error) {
    const axiosError = error as { response?: { status?: number; data?: { message?: string } } };
    const status = axiosError?.response?.status;
    const backendMessage = axiosError?.response?.data?.message;
    console.error('Error approving order', error);

    if (status === 409) {
      addToast(backendMessage || 'Pedido já está em outro estado ou conflito de dados. Atualize a lista.', 'error');
      loadOrders();
    } else if (status === 403) {
      addToast('Você não tem permissão para aprovar este pedido.', 'error');
    } else {
      addToast(backendMessage || 'Não foi possível aprovar o pedido.', 'error');
    }
  }
};

const handleShipClick = async (event: React.MouseEvent, id: string) => {
  event.stopPropagation();
  if (!confirm('Confirm shipment of this order?')) return;
  try {
    await OrderService.ship(id);
    setOrders(orders.map(_order => _order.id === id ? { ..._order, status: 'SHIPPED' } : _order));
    addToast('Pedido enviado com sucesso!', 'success');
  } catch (error) {
    console.error('Error shipping order', error);
    addToast('Não foi possível marcar como enviado.', 'error');
  }
};

const handleDeliveredClick = async (event: React.MouseEvent, id: string) => {
  event.stopPropagation();
  if (!confirm('Mark as DELIVERED?')) return;
  try {
    await OrderService.delivered(id);
    setOrders(orders.map(_order => _order.id === id ? { ..._order, status: 'DELIVERED' } : _order));
    addToast('Pedido entregue com sucesso!', 'success');
  } catch (error) {
    console.error('Error completing order', error);
    addToast('Could not complete order. Please try again.', 'error');
  }
};

  /**
   * Filters orders based on search term, status, and date.
   * Expects: Order[] orders, string searchTerm, string statusFilter, string dateFilter
   * Returns: Order[] - filtered list of orders matching all active criteria
   */
  const filteredOrders = orders.filter(order => {
    const matchesSearch = order.id.toLowerCase().includes(searchTerm.toLowerCase()) ||
      order.customerName.toLowerCase().includes(searchTerm.toLowerCase());
    const matchesStatus = statusFilter ? order.status === statusFilter : true;
    const matchesDate = dateFilter ? order.createdAt?.startsWith(dateFilter) : true;

    return matchesSearch && matchesStatus && matchesDate;
  });

    return (
        <div className="space-y-6">
<div className="flex flex-col gap-2 px-4 md:flex-row md:items-center md:justify-between md:px-0">
  <div>
<h1 className="text-2xl font-bold text-gray-800">Pedidos</h1>
        <p className="text-gray-500">Gerencie os pedidos da loja</p>
  </div>
</div>

      <div className="bg-white p-4 rounded-xl shadow-sm border border-gray-100 mx-4 md:mx-0">
        <div className="flex flex-col gap-3 md:flex-row md:gap-4">
          <div className="relative flex-1">
            <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={18} />
            <input
              type="text"
              placeholder="Buscar por ID do pedido ou cliente..."
              className="w-full pl-10 pr-4 py-2 border border-gray-200 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
              value={searchTerm}
              onChange={(event) => setSearchTerm(event.target.value)}
              aria-label="Buscar por pedido ou cliente"
              data-testid="order-search-input"
            />
          </div>

          <select
            value={statusFilter}
            onChange={(event) => setStatusFilter(event.target.value)}
            className="w-full px-4 py-2 border border-gray-200 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 bg-white text-sm text-gray-700 font-bold md:w-auto"
            aria-label="Filtrar por status"
            data-testid="order-status-filter"
          >
            <option value="">Todos Status</option>
            <option value="PENDING">Pendente</option>
            <option value="PAID">Pago</option>
            <option value="SHIPPED">Enviado</option>
            <option value="DELIVERED">Entregue</option>
            <option value="CANCELED">Cancelado</option>
          </select>

          <input
            type="date"
            value={dateFilter}
            onChange={(event) => setDateFilter(event.target.value)}
            className="w-full px-4 py-2 border border-gray-200 rounded-lg outline-none focus:ring-2 focus:ring-indigo-500 bg-white text-sm text-gray-700 font-bold md:w-auto"
            aria-label="Filtrar por data"
            data-testid="order-date-filter"
          />
        </div>
      </div>

            {/* Orders Table - Desktop */}
            <div className="hidden md:block bg-white rounded-xl border border-gray-100 shadow-sm overflow-hidden" data-testid={isLoading ? "orders-loading" : "orders-loaded"}>
                <div className="overflow-x-auto">
                    <table className="w-full text-left" data-testid="order-table">
<thead className="bg-gray-50 text-[10px] uppercase tracking-wider text-gray-500 font-bold">
  <tr>
<th className="p-4">Pedido</th>
<th className="p-4">Cliente</th>
<th className="p-4">Total</th>
<th className="p-4 text-center">Status</th>
<th className="p-4 text-center">Data</th>
<th className="p-4 text-right">Ações</th>
  </tr>
</thead>
                        <tbody className="divide-y divide-gray-100">
                            {isLoading ? (
[...Array(5)].map((_unused, _index) => (
              <tr key={_index}>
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
                                        data-testid={`order-row-${order.id}`}
                                    >
          <td className="p-4 max-w-[120px]">
            <p className="font-mono text-xs text-indigo-600 font-bold truncate" title={`#${order.orderNumber ? String(order.orderNumber) : (order.id || '—')}`}>#{order.orderNumber ? String(order.orderNumber) : (order.id?.slice(28) || '—')}</p>
          </td>
                                        <td className="p-4 font-medium text-gray-800 truncate max-w-[150px] lg:max-w-[200px]" title={order.customerName}>
                                            {order.customerName}
                                        </td>
                                        <td className="p-4 font-bold text-gray-800">
                                            <span title={wasChargedWithInterest(order) ? `Cobrado com juros (base: ${formatPrice(baseTotal(order))})` : undefined}>
                                                {formatPrice(chargedTotal(order))}
                                            </span>
                                            {wasChargedWithInterest(order) && (
                                                <span className="ml-1.5 align-middle text-[10px] font-bold text-amber-600 bg-amber-50 border border-amber-200 px-1.5 py-0.5 rounded">
                                                    c/ juros
                                                </span>
                                            )}
                                        </td>
<td className="p-4 text-center">
            <StatusBadge status={order.status} />
          </td>
          <td className="p-4 text-sm text-gray-500 text-center">
            {formatDate(order.createdAt)}
          </td>
                                        <td className="p-4 text-right">
                                            <div className="flex justify-end gap-2">
                                                {order.status === 'PENDING' && (
                                                    <button
                                                        onClick={(event) => handleApproveClick(event, order.id)}
                                                        className="p-1.5 text-emerald-600 hover:bg-emerald-50 rounded"
                                                        title="Aprovar Pedido"
                                                    >
                                                        <CheckCircle size={18} />
                                                    </button>
                                                )}
                                                {order.status === 'PAID' && (
                                                    <button
                                                        onClick={(event) => handleShipClick(event, order.id)}
                                                        className="p-1.5 text-blue-600 hover:bg-blue-50 rounded"
                                                        title="Marcar como Enviado"
                                                    >
                                                        <Truck size={18} />
                                                    </button>
                                                )}
                                                {order.status === 'SHIPPED' && (
                                                    <button
                                                        onClick={(event) => handleDeliveredClick(event, order.id)}
                                                        className="p-1.5 text-violet-600 hover:bg-violet-50 rounded"
                                                        title="Finalizar Pedido"
                                                    >
                                                        <CheckCircle size={18} />
                                                    </button>
                                                )}
                                                {order.status !== 'CANCELED' && (
                                                    <button
                                                        onClick={(event) => handleCancelClick(event, order.id)}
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
    [...Array(3)].map((_unused, _index) => (
      <div key={_index} className="h-40 bg-gray-100 rounded-xl animate-pulse" />
    ))
  ) : filteredOrders.length === 0 ? (
    <div className="text-center py-10 text-gray-400 font-medium">
      No orders found.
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
                                    <span className="text-sm font-bold text-gray-800 flex items-center gap-1.5"
                                        title={wasChargedWithInterest(order) ? `Cobrado com juros (base: ${formatPrice(baseTotal(order))})` : undefined}>
                                        {formatPrice(chargedTotal(order))}
                                        {wasChargedWithInterest(order) && (
                                            <span className="text-[10px] font-bold text-amber-600 bg-amber-50 border border-amber-200 px-1.5 py-0.5 rounded">
                                                c/ juros
                                            </span>
                                        )}
                                    </span>
                                    <div className="flex gap-2">
                                        <button 
                                            onClick={(event) => { event.stopPropagation(); handleOrderDetail(order); }}
                                            className="px-3 py-1.5 bg-indigo-50 text-indigo-600 rounded-lg text-xs font-bold flex items-center gap-1"
                                        >
                                            Ver <Eye size={14} />
                                        </button>
                                        {order.status === 'PENDING' && (
                                            <button 
                                                onClick={(event) => handleApproveClick(event, order.id)}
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
                        onChange={(event) => setCancelReason(event.target.value)}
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
