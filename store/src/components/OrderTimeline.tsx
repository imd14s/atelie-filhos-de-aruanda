import React from 'react';
import { OrderStatusHistoryItem } from '../types/order';

interface OrderTimelineProps {
  history: OrderStatusHistoryItem[];
}

const statusColors: Record<string, string> = {
  PENDING: 'bg-yellow-400',
  PAID: 'bg-blue-400',
  SHIPPED: 'bg-indigo-400',
  OUT_FOR_DELIVERY: 'bg-blue-500',
  DELIVERED: 'bg-green-400',
  CANCELED: 'bg-red-400',
};

const OrderTimeline: React.FC<OrderTimelineProps> = ({ history }) => {
  if (!history || history.length === 0) return null;

  const formatDateTime = (dateString: string): string => {
    const date = new Date(dateString);
    return date.toLocaleDateString('pt-BR', { day: '2-digit', month: 'short', year: 'numeric', hour: '2-digit', minute: '2-digit' });
  };

  return (
    <div className="space-y-0" role="list" aria-label="Histórico do pedido">
      {[...history].reverse().map((item, index) => (
        <div key={index} className="flex gap-3" role="listitem">
          <div className="flex flex-col items-center">
            <div className={`w-2.5 h-2.5 rounded-full shrink-0 mt-1.5 ${statusColors[item.status] || 'bg-gray-400'}`} />
            {index < history.length - 1 && <div className="w-0.5 flex-1 bg-gray-200 mt-1" />}
          </div>
          <div className="pb-4">
            <p className="text-sm font-semibold text-gray-800">{item.description || item.status}</p>
            <p className="text-xs text-gray-400">{formatDateTime(item.createdAt)}</p>
          </div>
        </div>
      ))}
    </div>
  );
};

export default OrderTimeline;
