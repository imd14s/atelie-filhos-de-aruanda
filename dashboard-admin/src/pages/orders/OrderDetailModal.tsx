import type { Order } from '../../types/order';
import BaseModal from '../../components/ui/BaseModal';
import { FileText, Truck, Calendar, CreditCard, Tag, Package, ExternalLink, RefreshCcw, CheckCircle, AlertTriangle, Loader2 } from 'lucide-react';
import { getImageUrl } from '../../utils/imageUtils';
import { useState } from 'react';
import { OrderService } from '../../services/OrderService';

interface OrderDetailModalProps {
    isOpen: boolean;
    onClose: () => void;
    order: Order | null;
}

export default function OrderDetailModal({ isOpen, onClose, order }: OrderDetailModalProps) {
    const [isGeneratingReverse, setIsGeneratingReverse] = useState(false);
    const [isRefunding, setIsRefunding] = useState(false);
    const [showRefundConfirm, setShowRefundConfirm] = useState(false);

    if (!order) return null;

    const handleCreateReverseLogistics = async () => {
        if (!order) return;
        
        setIsGeneratingReverse(true);
        try {
            await OrderService.createReverseLogistics(order.id);
            alert('Solicitação de logística reversa enviada com sucesso!');
            // Idealmente deveríamos atualizar o estado do pedido aqui ou fechar o modal
            onClose();
        } catch (error) {
            console.error('Erro ao gerar logística reversa:', error);
            alert('Ocorreu um erro ao gerar a logística reversa.');
        } finally {
            setIsGeneratingReverse(false);
        }
    };

    const handleRefund = async () => {
        if (!order) return;
        setIsRefunding(true);
        try {
            const result = await OrderService.refund(order.id);
            alert(`Reembolso processado com sucesso!\nID: ${result.refundId}`);
            setShowRefundConfirm(false);
            onClose();
        } catch (error: unknown) {
            const axiosErr = error as { response?: { data?: { message?: string } } };
            const msg = axiosErr?.response?.data?.message || 'Ocorreu um erro ao processar o reembolso.';
            alert(msg);
        } finally {
            setIsRefunding(false);
        }
    };

    const getStatusBadge = (status: string) => {
        const styles: Record<string, string> = {
            PAID: 'bg-emerald-100 text-emerald-700',
            PENDING: 'bg-amber-100 text-amber-700',
            CANCELED: 'bg-rose-100 text-rose-700',
            SHIPPED: 'bg-sky-100 text-sky-700',
            DELIVERED: 'bg-violet-100 text-violet-700'
        };
        return (
            <span className={`px-2.5 py-1 rounded-full text-xs font-bold ${styles[status] || 'bg-gray-100 text-gray-700'}`}>
                {status === 'PAID' ? 'Pago' :
                    status === 'PENDING' ? 'Pendente' :
                        status === 'CANCELED' ? 'Cancelado' :
                            status === 'SHIPPED' ? 'Enviado' :
                                status === 'DELIVERED' ? 'Entregue' :
                                    status}
            </span>
        );
    };

    return (
        <BaseModal isOpen={isOpen} onClose={onClose} title="Detalhes do Pedido" maxWidth="max-w-3xl">
            <div className="space-y-6">
                {/* Header Info */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div className="bg-gray-50 p-4 rounded-xl space-y-3">
                        <div className="flex flex-col gap-1 mb-2">
                            <span className="text-[10px] uppercase font-black text-gray-400 tracking-widest">Identificador do Pedido</span>
                            <span className="font-mono text-xs text-gray-600 font-bold bg-white px-2 py-1 rounded border border-gray-100 w-fit">
                                #{order.id}
                            </span>
                        </div>
                        <div className="flex items-center gap-2 text-gray-500">
                            <Calendar size={16} />
                            <span className="text-sm">Realizado em: {new Date(order.createdAt).toLocaleString('pt-BR')}</span>
                        </div>
                        <div className="flex items-center gap-2">
                            <span className="text-sm font-semibold text-gray-700">Status Atual:</span>
                            {getStatusBadge(order.status)}
                        </div>
                    </div>
                    <div className="bg-gray-50 p-4 rounded-xl space-y-3">
                        <div className="flex items-center gap-2 text-gray-500">
                            <CreditCard size={16} />
                            <div className="text-sm flex-1 space-y-2">
                                <p className="flex justify-between">
                                    <span className="text-gray-500">Produtos:</span>
                                    <span className="font-medium">{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(order.totalAmount || 0)}</span>
                                </p>
                                <p className="flex justify-between">
                                    <span className="text-gray-500">Frete:</span>
                                    <span className="font-medium">{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(order.shippingCost || 0)}</span>
                                </p>
                                {(order.discount && order.discount > 0) ? (
                                    <p className="flex justify-between text-emerald-600 font-bold">
                                        <span>Desconto {order.paymentMethod ? `(${order.paymentMethod})` : ''}:</span>
                                        <span>- {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(order.discount)}</span>
                                    </p>
                                ) : null}
                                <p className="flex justify-between font-bold text-gray-800 border-t border-gray-200 pt-2 mt-2 text-base">
                                    <span>Total Final:</span>
                                    <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format((order.totalAmount || 0) + (order.shippingCost || 0) - (order.discount || 0))}</span>
                                </p>
                            </div>
                        </div>
                        <div className="flex items-center gap-2 text-gray-500 border-t border-gray-200 pt-2">
                            <Tag size={16} />
                            <span className="text-sm font-medium">Cliente: <span className="text-gray-800">{order.customerName}</span></span>
                        </div>
                    </div>
                </div>
                
                {/* Motivo do Cancelamento (Admin View) */}
                {order.status === 'CANCELED' && order.cancelReason && (
                    <div className="bg-rose-50 border border-rose-100 rounded-xl p-4 flex gap-3">
                        <Tag className="text-rose-500 shrink-0" size={20} />
                        <div>
                            <h4 className="text-sm font-bold text-rose-800 mb-1">Motivo do Cancelamento</h4>
                            <p className="text-sm text-rose-600 italic">"{order.cancelReason}"</p>
                        </div>
                    </div>
                )}

                {/* Documentos de Envio e Fiscal */}
                <div className="border border-indigo-100 rounded-xl overflow-hidden shadow-sm">
                    <div className="bg-indigo-50 px-4 py-2.5 border-b border-indigo-100 flex items-center gap-2">
                        <FileText size={18} className="text-indigo-600" />
                        <h3 className="text-sm font-bold text-indigo-800">Logística e Documentação</h3>
                    </div>
                    <div className="p-4 grid grid-cols-1 sm:grid-cols-2 gap-4">
                        {order.invoiceUrl ? (
                            <a href={order.invoiceUrl} target="_blank" rel="noreferrer" className="flex items-center justify-between p-3 bg-white border border-gray-200 rounded-lg hover:border-indigo-300 hover:shadow-md transition-all group">
                                <div className="flex items-center gap-3">
                                    <div className="p-2 bg-green-50 text-green-600 rounded-lg group-hover:bg-green-100">
                                        <FileText size={20} />
                                    </div>
                                    <span className="text-sm font-semibold text-gray-700">Nota Fiscal (NF-e)</span>
                                </div>
                                <ExternalLink size={16} className="text-gray-400 group-hover:text-indigo-600" />
                            </a>
                        ) : (
                            <div className="p-3 bg-gray-50 border border-dashed border-gray-200 rounded-lg flex items-center gap-3 opacity-60">
                                <FileText size={20} className="text-gray-400" />
                                <span className="text-sm text-gray-500 italic">NF-e não emitida</span>
                            </div>
                        )}

                        {order.labelUrlMe ? (
                            <a href={order.labelUrlMe} target="_blank" rel="noreferrer" className="flex items-center justify-between p-3 bg-white border border-gray-200 rounded-lg hover:border-indigo-300 hover:shadow-md transition-all group">
                                <div className="flex items-center gap-3">
                                    <div className="p-2 bg-blue-50 text-blue-600 rounded-lg group-hover:bg-blue-100">
                                        <Truck size={20} />
                                    </div>
                                    <span className="text-sm font-semibold text-gray-700">Etiqueta Mejor Envio</span>
                                </div>
                                <ExternalLink size={16} className="text-gray-400 group-hover:text-indigo-600" />
                            </a>
                        ) : (
                            <div className="p-3 bg-gray-50 border border-dashed border-gray-200 rounded-lg flex items-center gap-3 opacity-60">
                                <Truck size={20} className="text-gray-400" />
                                <span className="text-sm text-gray-500 italic">Etiqueta ME não gerada</span>
                            </div>
                        )}

                        <div className="sm:col-span-2 p-3 bg-indigo-50/50 rounded-lg border border-indigo-100">
                            <div className="flex flex-col gap-1">
                                <span className="text-[10px] uppercase font-black text-indigo-400 tracking-widest">Código de Rastreamento</span>
                                <div className="flex items-center justify-between">
                                    <span className="font-mono text-lg text-indigo-800 font-bold tracking-wider">{order.trackingCode || 'AGUARDANDO ENVIO'}</span>
                                    {order.trackingCode && <Truck size={20} className="text-indigo-600" />}
                                </div>
                            </div>
                        </div>

                        {/* Logística Reversa */}
                        <div className="sm:col-span-2 mt-2 pt-4 border-t border-gray-100">
                            <div className="flex items-center justify-between mb-3">
                                <h4 className="text-sm font-bold text-gray-700 flex items-center gap-2">
                                    <Truck size={16} className="text-orange-500 rotate-180" />
                                    Logística Reversa (Devolução)
                                </h4>
                                {!order.reverseTrackingCode && order.status === 'CANCELED' && (
                                    <button 
                                        onClick={() => handleCreateReverseLogistics()}
                                        disabled={isGeneratingReverse}
                                        className="text-xs bg-orange-500 hover:bg-orange-600 text-white font-bold py-1.5 px-3 rounded-lg transition-colors flex items-center gap-2 disabled:opacity-50"
                                    >
                                        {isGeneratingReverse ? 'Gerando...' : 'Gerar Etiqueta Reversa'}
                                    </button>
                                )}
                            </div>
                            
                            {order.reverseTrackingCode ? (
                                <div className="p-3 bg-orange-50 rounded-lg border border-orange-100 flex items-center justify-between">
                                    <div className="flex flex-col">
                                        <span className="text-[10px] uppercase font-black text-orange-400 tracking-widest">Código de Devolução</span>
                                        <span className="font-mono text-base text-orange-800 font-bold">{order.reverseTrackingCode}</span>
                                    </div>
                                    <div className="p-2 bg-orange-100 text-orange-600 rounded-lg">
                                        <Truck size={20} className="rotate-180" />
                                    </div>
                                </div>
                            ) : (
                                <p className="text-xs text-gray-400 italic">Nenhum código de devolução gerado.</p>
                            )}
                        </div>

                        {/* Reembolso */}
                        <div className="sm:col-span-2 mt-2 pt-4 border-t border-gray-100">
                            <div className="flex items-center justify-between mb-3">
                                <h4 className="text-sm font-bold text-gray-700 flex items-center gap-2">
                                    <RefreshCcw size={16} className="text-emerald-500" />
                                    Reembolso (Mercado Pago)
                                </h4>
                                {!order.refundId && (order.status === 'CANCELED' || order.status === 'PAID') && !showRefundConfirm && (
                                    <button
                                        onClick={() => setShowRefundConfirm(true)}
                                        className="text-xs bg-emerald-500 hover:bg-emerald-600 text-white font-bold py-1.5 px-3 rounded-lg transition-colors flex items-center gap-2"
                                    >
                                        <RefreshCcw size={12} /> Solicitar Reembolso
                                    </button>
                                )}
                            </div>

                            {order.refundId ? (
                                <div className="p-3 bg-emerald-50 rounded-lg border border-emerald-100 flex items-center justify-between">
                                    <div className="flex flex-col">
                                        <span className="text-[10px] uppercase font-black text-emerald-400 tracking-widest">Reembolso Efetuado</span>
                                        <span className="font-mono text-base text-emerald-800 font-bold">{order.refundId}</span>
                                    </div>
                                    <div className="p-2 bg-emerald-100 text-emerald-600 rounded-lg">
                                        <CheckCircle size={20} />
                                    </div>
                                </div>
                            ) : showRefundConfirm ? (
                                <div className="p-4 bg-amber-50 rounded-lg border border-amber-200">
                                    <div className="flex items-start gap-3 mb-3">
                                        <AlertTriangle size={20} className="text-amber-500 shrink-0 mt-0.5" />
                                        <div>
                                            <p className="text-sm font-bold text-amber-800 mb-1">Confirmação de Reembolso</p>
                                            <p className="text-xs text-amber-600">
                                                Essa ação irá solicitar o estorno integral do pagamento via Mercado Pago. O valor será devolvido ao cliente.
                                                <strong className="block mt-1">Essa ação não pode ser desfeita.</strong>
                                            </p>
                                        </div>
                                    </div>
                                    <div className="flex gap-2 justify-end">
                                        <button
                                            onClick={() => setShowRefundConfirm(false)}
                                            disabled={isRefunding}
                                            className="text-xs px-3 py-1.5 rounded-lg border border-gray-300 text-gray-600 hover:bg-gray-100 transition-colors font-semibold disabled:opacity-50"
                                        >
                                            Cancelar
                                        </button>
                                        <button
                                            onClick={handleRefund}
                                            disabled={isRefunding}
                                            className="text-xs bg-red-500 hover:bg-red-600 text-white font-bold py-1.5 px-4 rounded-lg transition-colors flex items-center gap-2 disabled:opacity-50"
                                        >
                                            {isRefunding ? <Loader2 size={12} className="animate-spin" /> : <RefreshCcw size={12} />}
                                            {isRefunding ? 'Processando...' : 'Confirmar Reembolso'}
                                        </button>
                                    </div>
                                </div>
                            ) : (
                                <p className="text-xs text-gray-400 italic">
                                    {order.status === 'CANCELED' || order.status === 'PAID'
                                        ? 'Nenhum reembolso solicitado para este pedido.'
                                        : 'Reembolso disponível apenas para pedidos pagos ou cancelados.'}
                                </p>
                            )}
                        </div>
                    </div>
                </div>

                {/* Itens do Pedido */}
                <div className="space-y-4">
                    <h3 className="text-sm font-bold text-gray-800 flex items-center gap-2">
                        <Package size={18} className="text-gray-400" />
                        Produtos Adquiridos
                    </h3>
                    <div className="border rounded-xl overflow-x-auto shadow-sm">
                        <table className="w-full text-left text-sm">
                            <thead className="bg-gray-50 border-b">
                                <tr>
                                    <th className="p-3 font-semibold text-gray-600">Produto</th>
                                    <th className="p-3 font-semibold text-gray-600 text-center">Qtd</th>
                                    <th className="p-3 font-semibold text-gray-600 text-right">Unitário</th>
                                    <th className="p-3 font-semibold text-gray-600 text-right">Subtotal</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-gray-100">
                                {order.items?.map((item, idx) => (
                                    <tr key={idx}>
                                        <td className="p-3">
                                            <div className="flex items-center gap-3">
                                                {(item.productImage && item.productImage.match(/\.(mp4|webm|ogg)$/i)) ? (
                                                    <video src={getImageUrl(item.productImage)} className="w-10 h-10 object-cover rounded-lg border bg-gray-100" muted loop playsInline />
                                                ) : (
                                                    <img 
                                                        src={getImageUrl(item.productImage)} 
                                                        alt={item.productName} 
                                                        className="w-10 h-10 object-cover rounded-lg border bg-gray-100" 
                                                        onError={(e) => {
                                                            (e.target as HTMLImageElement).src = '/logo.png';
                                                        }} 
                                                    />
                                                )}
                                                <span className="font-medium text-gray-800">{item.productName || 'Produto sem nome'}</span>
                                            </div>
                                        </td>
                                        <td className="p-3 text-center text-gray-600">{item.quantity}</td>
                                        <td className="p-3 text-right text-gray-600">
                                            {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(item.unitPrice)}
                                        </td>
                                        <td className="p-3 text-right font-semibold text-gray-800">
                                            {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(item.totalPrice)}
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </BaseModal>
    );
}
