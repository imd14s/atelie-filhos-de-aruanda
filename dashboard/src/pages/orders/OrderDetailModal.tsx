import type { Order } from '../../types/order';
import BaseModal from '../../components/ui/BaseModal';
import { FileText, Truck, Calendar, CreditCard, Tag, Package, ExternalLink, RefreshCcw, CheckCircle, AlertTriangle, Loader2, User, Mail, Hash, MapPin, XCircle, Ban, Phone, Printer, Eye, Download } from 'lucide-react';
import { getImageUrl } from '../../utils/imageUtils';
import { ProductImageLightbox } from '../../components/common/ProductImageLightbox';
import { useProductImageLightbox } from '../../hooks/useProductImageLightbox';
import { useState, useEffect } from 'react';
import { OrderService } from '../../services/OrderService';
import { useToast } from '../../context/ToastContext';
import { InvoiceEmissionModal } from '../../components/fiscal/InvoiceEmissionModal';
import { FiscalService, fiscalErrorMessage, invoiceIdFromUrl } from '../../services/FiscalService';
// MobileCard imports removed as they were not used or causing lint errors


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

interface OrderDetailModalProps {
    isOpen: boolean;
    onClose: () => void;
    order: Order | null;
}

export default function OrderDetailModal({ isOpen, onClose, order }: OrderDetailModalProps) {
    const lightbox = useProductImageLightbox();
    const [isGeneratingReverse, setIsGeneratingReverse] = useState(false);
    const [isRefunding, setIsRefunding] = useState(false);
    const [showRefundConfirm, setShowRefundConfirm] = useState(false);
    const [isCanceling, setIsCanceling] = useState(false);
    const [showCancelConfirm, setShowCancelConfirm] = useState(false);
    const [cancelReason, setCancelReason] = useState('');
    const [meBalance, setMeBalance] = useState<number | null>(null);
    const [meBalanceLoading, setMeBalanceLoading] = useState(false);
    const [meLabelInfo, setMeLabelInfo] = useState<{ status: string; trackingCode: string } | null>(null);
    const [manualTracking, setManualTracking] = useState('');
    const [manualLabelUrl, setManualLabelUrl] = useState('');
    const [cancelLabelReason, setCancelLabelReason] = useState('');
    const [showTrackingPrompt, setShowTrackingPrompt] = useState(false);
    const [trackingPromptCode, setTrackingPromptCode] = useState('');
    const [editingTrackingCode, setEditingTrackingCode] = useState(false);
    const [isGeneratingLabel, setIsGeneratingLabel] = useState(false);
    const [labelUrlOverride, setLabelUrlOverride] = useState<string | undefined>(undefined);
    const [showCancelLabelConfirm, setShowCancelLabelConfirm] = useState(false);

    useEffect(() => {
        if (isOpen) {
            setLabelUrlOverride(undefined);
        }
    }, [isOpen]);

    const resolvedLabelUrl = labelUrlOverride !== undefined ? labelUrlOverride : order?.labelUrlMe;
    const hasLabel = !!resolvedLabelUrl;

    const { addToast } = useToast();

    // Nota fiscal: o link gravado no pedido aponta para o DANFE protegido da API (aberto com o login do admin).
    const [invoiceModalOpen, setInvoiceModalOpen] = useState(false);
    const [invoiceUrlOverride, setInvoiceUrlOverride] = useState<string | undefined>(undefined);
    useEffect(() => {
        if (isOpen) {
            setInvoiceUrlOverride(undefined);
            setInvoiceModalOpen(false);
        }
    }, [isOpen]);
    const resolvedInvoiceUrl = invoiceUrlOverride ?? order?.invoiceUrl;
    const fiscalInvoiceId = invoiceIdFromUrl(resolvedInvoiceUrl);
    const canEmitInvoice = !!order && ['PAID', 'SHIPPED', 'OUT_FOR_DELIVERY', 'DELIVERED'].includes(order.status);

    /**
     * Abre o DANFE da nota do pedido numa nova aba.
     */
    const handleOpenInvoice = async () => {
        if (!fiscalInvoiceId) return;
        try {
            await FiscalService.openDanfe(fiscalInvoiceId);
        } catch (error) {
            addToast(fiscalErrorMessage(error, 'Não foi possível abrir a nota fiscal.'), 'error');
        }
    };

    // Melhor Envio handlers (must be before early return to keep hook order consistent)
    const isMelhorEnvio = order?.shippingProvider?.toUpperCase() === 'MELHOR_ENVIO';

    useEffect(() => {
        if (!isOpen || !order || !isMelhorEnvio) return;

        setManualTracking(order.trackingCode || '');
        setManualLabelUrl(order.labelUrlCustom || '');

        const loadMeData = async () => {
            setMeBalanceLoading(true);
            try {
                const balanceResult = await OrderService.getBalance();
                setMeBalance(balanceResult.balance);
            } finally {
                setMeBalanceLoading(false);
            }
        };
        loadMeData();
    }, [isOpen, order, isMelhorEnvio]);

    if (!order) return null;

    const formatBRL = (value: number) =>
        new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);
    // Total base (produtos + frete − desconto). chargedTotal = valor efetivamente cobrado
    // pelo provedor (com juros de parcelamento), quando o pagamento já foi liquidado.
    const baseTotal = order.finalTotal ?? ((order.totalAmount || 0) + (order.shippingCost || 0) - (order.discount || 0));
    const chargedTotal = order.paidAmount ?? baseTotal;
    const interestAmount = order.paidAmount != null ? order.paidAmount - baseTotal : 0;
    const hasInterest = interestAmount > 0.009;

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
            addToast(`Reembolso processado com sucesso! ID: ${result.refundId}`, 'success');
            setShowRefundConfirm(false);
            onClose();
        } catch (error: unknown) {
            const axiosErr = error as { response?: { data?: { message?: string } } };
            const _message = axiosErr?.response?.data?.message || 'Ocorreu um erro ao processar o reembolso.';
            addToast(_message, 'error');
        } finally {
            setIsRefunding(false);
        }
    };

    const handleCancelOrder = async () => {
        if (!order || !cancelReason.trim()) {
            alert('Por favor, informe o motivo do cancelamento.');
            return;
        }
        
        setIsCanceling(true);
        try {
            const sanitizedReason = cancelReason.replace(/<[^>]*>/g, '').trim();
            await OrderService.cancel(order.id, sanitizedReason);
            addToast('Pedido cancelado com sucesso!', 'success');
            setShowCancelConfirm(false);
            onClose();
        } catch (error) {
            const axiosError = error as { response?: { status?: number; data?: { message?: string } } };
            
            if (axiosError?.response?.status === 409) {
                addToast('Este pedido já foi cancelado.', 'error');
            } else {
                console.error('Erro ao cancelar pedido:', error);
                addToast('Ocorreu um erro ao cancelar o pedido.', 'error');
            }
        } finally {
            setIsCanceling(false);
        }
    };

    const handleGenerateLabel = async () => {
        if (!order) return;
        setIsGeneratingLabel(true);
        try {
            const result = await OrderService.generateLabel(order.id);
            if (result?.labelUrl) {
                setLabelUrlOverride(result.labelUrl);
                window.open(result.labelUrl, '_blank');
            }
            addToast('Etiqueta gerada com sucesso!', 'success');
        } catch {
            addToast('Erro ao gerar etiqueta.', 'error');
        } finally {
            setIsGeneratingLabel(false);
        }
    };

    const handleOpenLabel = () => {
        if (resolvedLabelUrl) window.open(resolvedLabelUrl, '_blank');
    };

    const handleSaveTracking = async () => {
        if (!order) return;
        try {
            await OrderService.updateShipping(order.id, { trackingCode: manualTracking });
            addToast('Código de rastreio salvo!', 'success');
        } catch {
            addToast('Erro ao salvar código de rastreio.', 'error');
        }
    };

    const handleSaveLabelUrl = async () => {
        if (!order) return;
        try {
            await OrderService.updateShipping(order.id, { labelUrlCustom: manualLabelUrl });
            addToast('URL da etiqueta salva!', 'success');
        } catch {
            addToast('Erro ao salvar URL da etiqueta.', 'error');
        }
    };

    const handleCancelLabel = async () => {
        if (!order) return;
        try {
            await OrderService.cancelLabel(order.id, cancelLabelReason || 'Cancelamento manual');
            setLabelUrlOverride('');
            setShowCancelLabelConfirm(false);
            addToast('Etiqueta cancelada com sucesso!', 'success');
        } catch {
            addToast('Erro ao cancelar etiqueta.', 'error');
        }
    };

    const handlePrintDace = async (format: string) => {
        if (!order) return;
        try {
            const url = await OrderService.printDace(order.id, format);
            if (url) window.open(url, '_blank');
        } catch {
            addToast('Erro ao imprimir DACE.', 'error');
        }
    };

    const handleShipOrder = async () => {
        if (!order) return;
        if (!order.trackingCode && !order.labelUrlMe) {
            setShowTrackingPrompt(true);
            return;
        }
        try {
            await OrderService.ship(order.id);
            addToast('Pedido marcado como enviado!', 'success');
            onClose();
        } catch {
            addToast('Erro ao marcar como enviado.', 'error');
        }
    };

    const handleTrackingPromptSave = async () => {
        if (!order) return;
        try {
            if (trackingPromptCode.trim()) {
                await OrderService.updateShipping(order.id, { trackingCode: trackingPromptCode.trim() });
            }
            await OrderService.ship(order.id);
            addToast('Pedido marcado como enviado!', 'success');
            setShowTrackingPrompt(false);
            onClose();
        } catch {
            addToast('Erro ao processar.', 'error');
        }
    };

    return (
        <BaseModal isOpen={isOpen} onClose={onClose} title="Detalhes do Pedido" maxWidth="max-w-3xl">
            <div className="space-y-6">
                {/* Header Info */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    {/* Informações Básicas */}
                    <div className="bg-gray-50 p-5 rounded-2xl border border-gray-100 space-y-4">
                        <div className="flex flex-col gap-1">
                            <span className="text-[10px] uppercase font-black text-gray-400 tracking-widest">Identificador do Pedido</span>
<span className="font-mono text-sm text-indigo-600 font-bold bg-white px-3 py-1.5 rounded-lg border border-indigo-50 w-fit shadow-sm">
            #{order.orderNumber || order.id?.slice(28) || '—'}
          </span>
                        </div>
                        <div className="space-y-3 pt-2">
                            <div className="flex items-center gap-3 text-gray-600">
                                <div className="p-2 bg-white rounded-lg border border-gray-100 shadow-sm text-indigo-500">
                                    <Calendar size={18} />
                                </div>
                                <div className="flex flex-col">
                                    <span className="text-[10px] uppercase font-bold text-gray-400">Data do Pedido</span>
                                    <span className="text-sm font-medium">{new Date(order.createdAt).toLocaleString('pt-BR')}</span>
                                </div>
                            </div>
                            <div className="flex items-center gap-3">
                                <div className="p-2 bg-white rounded-lg border border-gray-100 shadow-sm text-indigo-500">
                                    <CheckCircle size={18} />
                                </div>
                                <div className="flex flex-col">
                                    <span className="text-[10px] uppercase font-bold text-gray-400">Status do Pagamento</span>
                                    <div className="mt-0.5">{getStatusBadge(order.status)}</div>
                                </div>
                            </div>
                        </div>
                    </div>

                    {/* Resumo Financeiro */}
                    <div className="bg-gray-900 p-5 rounded-2xl text-white space-y-4 shadow-xl shadow-gray-200/50">
                        <div className="flex items-center gap-2 mb-2">
                            <CreditCard size={18} className="text-indigo-400" />
                            <h3 className="text-xs font-black uppercase tracking-widest text-indigo-300">Resumo Financeiro</h3>
                        </div>
                        <div className="space-y-2.5">
                            <div className="flex justify-between text-sm">
                                <span className="text-gray-400">Subtotal:</span>
                                <span className="font-medium text-gray-200">{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(order.totalAmount || 0)}</span>
                            </div>
                            <div className="flex justify-between text-sm">
                                <span className="text-gray-400">Frete:</span>
                                <span className="font-medium text-gray-200">{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(order.shippingCost || 0)}</span>
                            </div>
                            {order.couponCode ? (
                                <div className="flex justify-between items-center text-sm">
                                    <span className="text-gray-400 flex items-center gap-1.5">
                                        <Tag size={12} className="text-emerald-400" />
                                        Cupom:
                                    </span>
                                    <span className="font-mono font-bold text-emerald-300 bg-emerald-500/10 px-2 py-0.5 rounded border border-emerald-500/20 uppercase tracking-wider">
                                        {order.couponCode}
                                    </span>
                                </div>
                            ) : null}
                            {(order.discount && order.discount > 0) ? (
                                <div className="flex justify-between text-sm text-emerald-400 font-bold">
                                    <span>Desconto:</span>
                                    <span>- {formatBRL(order.discount)}</span>
                                </div>
                            ) : null}
                            {hasInterest ? (
                                <div className="flex justify-between text-sm text-amber-400 font-bold">
                                    <span>Juros:</span>
                                    <span>+ {formatBRL(interestAmount)}</span>
                                </div>
                            ) : null}
                            <div className="pt-3 border-t border-gray-800 flex justify-between items-end">
                                <div className="flex flex-col">
                                    <span className="text-[10px] uppercase font-bold text-gray-500">Total do Pedido</span>
                                    <span className="text-2xl font-black text-white">
                                        {formatBRL(chargedTotal)}
                                    </span>
                                </div>
                                {order.paymentMethod && (
                                    <div className="flex flex-col items-end">
                                        <span className="text-[10px] uppercase font-bold text-gray-500">Método</span>
              <span className="text-xs font-bold bg-indigo-500/20 text-indigo-400 px-2 py-1 rounded-md border border-indigo-500/30">
                {order.paymentMethod.toUpperCase()} {order.installments && order.installments > 1 ? `(${order.installments}x de ${formatBRL(chargedTotal / order.installments)})` : ''}
              </span>
                                    </div>
                                )}
                            </div>
                            {/* VGV: Valor Geral de Vendas (base, sem juros de parcelamento) — receita da loja. */}
                            <div className="pt-2 border-t border-gray-800/50 flex justify-between text-[11px] text-gray-500">
                                <span className="uppercase font-bold tracking-wider" title="Valor Geral de Vendas — base sem juros de parcelamento">VGV</span>
                                <span className="font-semibold text-gray-400">{formatBRL(baseTotal)}</span>
                            </div>
                        </div>
                    </div>
                </div>

                {/* Ações de Gestão (Cancelamento) */}
                {order.status !== 'CANCELED' && (
                    <div className="bg-white border-2 border-dashed border-gray-100 rounded-2xl p-4 shadow-sm">
                        {!showCancelConfirm ? (
                            <div className="flex items-center justify-between">
                                <div className="flex items-center gap-3">
                                    <div className="p-2 bg-rose-50 text-rose-500 rounded-lg">
                                        <Ban size={20} />
                                    </div>
                                    <div>
                                        <h4 className="text-sm font-bold text-gray-800">Cancelar Venda</h4>
                                        <p className="text-xs text-gray-500 text-pretty">A interrupção da venda pode ser feita em qualquer etapa do ciclo.</p>
                                    </div>
                                </div>
                                <button
                                    onClick={() => setShowCancelConfirm(true)}
                                    className="bg-rose-50 text-rose-600 hover:bg-rose-100 px-4 py-2 rounded-xl text-xs font-bold transition-all border border-rose-200"
                                >
                                    Iniciar Cancelamento
                                </button>
                            </div>
                        ) : (
                            <div className="space-y-3 animate-in fade-in slide-in-from-top-2 duration-300">
                                <div className="flex items-center gap-2 text-rose-600 mb-1">
                                    <AlertTriangle size={18} />
                                    <h4 className="text-sm font-black uppercase tracking-tight">Confirmar Cancelamento</h4>
                                </div>
                                <textarea
                                    value={cancelReason}
                                    onChange={(event) => setCancelReason(event.target.value)}
                                    placeholder="Descreva o motivo do cancelamento (Ex: Cliente desistiu, erro no estoque...)"
                                    className="w-full text-sm border border-rose-200 rounded-xl p-3 focus:ring-2 focus:ring-rose-500 outline-none min-h-[80px]"
                                />
                                <div className="flex justify-end gap-2">
                                    <button
                                        onClick={() => setShowCancelConfirm(false)}
                                        className="px-4 py-2 text-xs font-bold text-gray-500 hover:bg-gray-100 rounded-lg transition-colors"
                                    >
                                        Desistir
                                    </button>
                                    <button
                                        onClick={handleCancelOrder}
                                        disabled={isCanceling || !cancelReason.trim()}
                                        className="bg-rose-600 text-white px-5 py-2 rounded-lg text-xs font-bold shadow-lg shadow-rose-200 transition-all hover:scale-105 active:scale-95 disabled:opacity-50 flex items-center gap-2"
                                    >
                                        {isCanceling ? <Loader2 size={14} className="animate-spin" /> : <XCircle size={14} />}
                                        Confirmar Cancelamento
                                    </button>
                                </div>
                            </div>
                        )}
                    </div>
                )}

                {/* Informações do Cliente e Entrega */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <div className="border border-gray-100 rounded-2xl overflow-hidden shadow-sm bg-white">
                        <div className="bg-gray-50 px-4 py-3 border-b border-gray-100 flex items-center justify-between">
                            <div className="flex items-center gap-2">
                                <User size={18} className="text-indigo-600" />
                                <h3 className="text-sm font-bold text-gray-800">Dados do Cliente</h3>
                            </div>
                        </div>
                        <div className="p-4 space-y-4 font-inter">
                            <div className="flex items-center gap-3">
                                <div className="p-2 bg-indigo-50 text-indigo-600 rounded-xl">
                                    <User size={18} />
                                </div>
                                <div className="flex flex-col">
                                    <span className="text-[10px] uppercase font-bold text-gray-400">Nome Completo</span>
                                    <span className="text-sm font-bold text-gray-800 truncate block w-full max-w-[200px] md:max-w-none" title={order.customerName}>
                                        {order.customerName}
                                    </span>
                                </div>
                            </div>
                            <div className="flex items-center gap-3">
                                <div className="p-2 bg-indigo-50 text-indigo-600 rounded-xl">
                                    <Mail size={18} />
                                </div>
                                <div className="flex flex-col">
                                    <span className="text-[10px] uppercase font-bold text-gray-400">E-mail</span>
                                    <span className="text-sm font-medium text-gray-700 truncate block w-full max-w-[200px] md:max-w-none" title={order.customerEmail || ''}>
                                        {order.customerEmail || 'Não informado'}
                                    </span>
                                </div>
                            </div>
                            <div className="flex items-center gap-3">
                                <div className="p-2 bg-indigo-50 text-indigo-600 rounded-xl">
                                    <Hash size={18} />
                                </div>
                                <div className="flex flex-col">
                                    <span className="text-[10px] uppercase font-bold text-gray-400">CPF/CNPJ</span>
                                    <span className="text-sm font-medium text-gray-700">{order.customerDocument || 'Não informado'}</span>
                                </div>
                            </div>
                            <div className="flex items-center gap-3">
                                <div className="p-2 bg-indigo-50 text-indigo-600 rounded-xl">
                                    <Phone size={18} />
                                </div>
                                <div className="flex flex-col">
                                    <span className="text-[10px] uppercase font-bold text-gray-400">Telefone</span>
                                    <span className="text-sm font-medium text-gray-700">{order.customerPhone || 'Não informado'}</span>
                                </div>
                            </div>
                        </div>
                    </div>

                    <div className="border border-gray-100 rounded-2xl overflow-hidden shadow-sm bg-white">
                        <div className="bg-gray-50 px-4 py-3 border-b border-gray-100 flex items-center justify-between">
                            <div className="flex items-center gap-2">
                                <MapPin size={18} className="text-indigo-600" />
                                <h3 className="text-sm font-bold text-gray-800">Endereço de Entrega</h3>
                            </div>
                        </div>
                        <div className="p-4 flex items-start gap-3">
                            <div className="p-2 bg-indigo-50 text-indigo-600 rounded-xl shrink-0">
                                <MapPin size={18} />
                            </div>
                            <div className="flex flex-col">
                                <span className="text-[10px] uppercase font-bold text-gray-400">Local de Entrega</span>
                                <span className="text-sm font-medium text-gray-700 leading-relaxed italic">
                                    {order.shippingAddress || 'Endereço completo não disponível na listagem rápida.'}
                                </span>
                            </div>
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
                        <div className="sm:col-span-2 p-3 bg-white border border-gray-100 rounded-lg flex items-center gap-3">
                            <div className="p-2 bg-indigo-50 text-indigo-600 rounded-lg">
                                <Truck size={20} />
                            </div>
                            <div className="flex flex-col">
                                <span className="text-[10px] uppercase font-black text-indigo-400 tracking-widest">Transportadora Escolhida</span>
<span className="text-sm font-bold text-gray-800 uppercase">{order.shippingProvider || 'NÃO INFORMADO'}{order.shippingServiceName ? ` — ${order.shippingServiceName}` : ''}</span>
                            </div>
                        </div>
                        {resolvedInvoiceUrl && fiscalInvoiceId ? (
                            <button type="button" onClick={handleOpenInvoice} className="flex min-h-[44px] w-full items-center justify-between p-3 bg-white border border-gray-200 rounded-lg hover:border-indigo-300 hover:shadow-md transition-all group">
                                <div className="flex items-center gap-3">
                                    <div className="p-2 bg-green-50 text-green-600 rounded-lg group-hover:bg-green-100">
                                        <FileText size={20} />
                                    </div>
                                    <span className="text-sm font-semibold text-gray-700">Nota Fiscal (NF-e)</span>
                                </div>
                                <ExternalLink size={16} className="text-gray-400 group-hover:text-indigo-600" />
                            </button>
                        ) : resolvedInvoiceUrl ? (
                            <a href={resolvedInvoiceUrl} target="_blank" rel="noreferrer" className="flex items-center justify-between p-3 bg-white border border-gray-200 rounded-lg hover:border-indigo-300 hover:shadow-md transition-all group">
                                <div className="flex items-center gap-3">
                                    <div className="p-2 bg-green-50 text-green-600 rounded-lg group-hover:bg-green-100">
                                        <FileText size={20} />
                                    </div>
                                    <span className="text-sm font-semibold text-gray-700">Nota Fiscal (NF-e)</span>
                                </div>
                                <ExternalLink size={16} className="text-gray-400 group-hover:text-indigo-600" />
                            </a>
                        ) : canEmitInvoice ? (
                            <button type="button" onClick={() => setInvoiceModalOpen(true)} className="flex min-h-[44px] w-full items-center justify-between p-3 bg-white border border-dashed border-indigo-300 rounded-lg hover:border-indigo-500 hover:shadow-md transition-all group">
                                <div className="flex items-center gap-3">
                                    <div className="p-2 bg-indigo-50 text-indigo-600 rounded-lg group-hover:bg-indigo-100">
                                        <FileText size={20} />
                                    </div>
                                    <span className="text-sm font-semibold text-indigo-700">Emitir nota fiscal</span>
                                </div>
                            </button>
                        ) : (
                            <div className="p-3 bg-gray-50 border border-dashed border-gray-200 rounded-lg flex items-center gap-3 opacity-60">
                                <FileText size={20} className="text-gray-400" />
                                <span className="text-sm text-gray-500 italic">NF-e não emitida</span>
                            </div>
                        )}

                        {hasLabel ? (
                            <button onClick={handleOpenLabel} className="flex items-center justify-between p-3 bg-white border border-indigo-300 rounded-lg hover:border-indigo-500 hover:shadow-md transition-all group w-full">
                                <div className="flex items-center gap-3">
                                    <div className="p-2 bg-emerald-50 text-emerald-600 rounded-lg group-hover:bg-emerald-100">
                                        <Eye size={20} />
                                    </div>
                                    <span className="text-sm font-semibold text-emerald-700 group-hover:text-emerald-800">Visualizar Etiqueta</span>
                                </div>
                                <ExternalLink size={16} className="text-gray-400 group-hover:text-indigo-600" />
                            </button>
                        ) : isMelhorEnvio ? (
                            <button onClick={handleGenerateLabel} disabled={isGeneratingLabel}
                                className="flex items-center justify-between p-3 bg-white border border-dashed border-indigo-300 rounded-lg hover:border-indigo-500 hover:shadow-md transition-all group w-full disabled:opacity-50 disabled:cursor-not-allowed">
                                <div className="flex items-center gap-3">
                                    <div className="p-2 bg-indigo-50 text-indigo-600 rounded-lg group-hover:bg-indigo-100">
                                        {isGeneratingLabel ? <Loader2 size={20} className="animate-spin" /> : <Download size={20} />}
                                    </div>
                                    <span className="text-sm font-semibold text-indigo-600 group-hover:text-indigo-800">
                                        {isGeneratingLabel ? 'Gerando…' : 'Gerar Etiqueta'}
                                    </span>
                                </div>
                                <ExternalLink size={16} className="text-indigo-400 group-hover:text-indigo-600" />
                            </button>
                        ) : (
                            <div className="p-3 bg-gray-50 border border-dashed border-gray-200 rounded-lg flex items-center gap-3 opacity-60">
                                <Truck size={20} className="text-gray-400" />
                                <span className="text-sm text-gray-500 italic">Etiqueta não gerada</span>
                            </div>
                        )}

                        <div className="sm:col-span-2 p-3 bg-indigo-50/50 rounded-lg border border-indigo-100">
                            <div className="flex flex-col gap-1">
                                <span className="text-[10px] uppercase font-black text-indigo-400 tracking-widest">Código de Rastreamento</span>
                                <div className="flex items-center justify-between gap-2">
                                    {editingTrackingCode ? (
                                        <div className="flex items-center gap-2 flex-1">
                                            <input
                                                type="text"
                                                value={manualTracking}
                                                onChange={event => setManualTracking(event.target.value)}
                                                placeholder="Código de Rastreio"
                                                className="flex-1 text-sm border border-indigo-200 rounded-lg px-2 py-1.5 focus:ring-2 focus:ring-indigo-500 outline-none bg-white"
                                                autoFocus
                                                onKeyDown={event => { if (event.key === 'Enter') { handleSaveTracking(); setEditingTrackingCode(false); } }}
                                            />
                                            <button onClick={() => { handleSaveTracking(); setEditingTrackingCode(false); }} className="text-xs bg-indigo-500 hover:bg-indigo-600 text-white font-bold py-1.5 px-3 rounded-lg transition-colors">
                                                Salvar
                                            </button>
                                            <button onClick={() => setEditingTrackingCode(false)} className="text-xs text-gray-500 hover:text-gray-700 py-1.5 px-2">
                                                Cancelar
                                            </button>
                                        </div>
                                    ) : (
                                        <>
                                            <div className={`flex items-center gap-2 ${!order.labelUrlMe ? 'cursor-pointer hover:bg-indigo-100/50 rounded-lg px-2 py-1 -ml-2 group' : ''}`}
                                                onClick={() => { if (!order.labelUrlMe) { setManualTracking(order.trackingCode || ''); setEditingTrackingCode(true); } }}>
                                                <span className="font-mono text-lg text-indigo-800 font-bold tracking-wider">{order.trackingCode || 'AGUARDANDO ENVIO'}</span>
                                                {!order.trackingCode && !order.labelUrlMe && <span className="text-[10px] text-indigo-500 font-bold uppercase tracking-wider group-hover:underline">Editar</span>}
                                            </div>
                                            {order.trackingCode && !order.labelUrlMe && (
                                                <button onClick={() => { setManualTracking(order.trackingCode || ''); setEditingTrackingCode(true); }} className="text-indigo-600 hover:text-indigo-800 p-1" title="Editar código de rastreio">
                                                    <svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/></svg>
                                                </button>
                                            )}
                                            {order.trackingCode && order.labelUrlMe && (
                                                <span className="text-[9px] text-indigo-400 font-bold uppercase tracking-wider italic" title="Código vinculado à etiqueta ME. Cancele a etiqueta para alterar.">Vinculado à etiqueta</span>
                                            )}
                                        </>
                                    )}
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

                        {/* Cancelar Etiqueta (visível apenas quando há etiqueta) */}
                        {hasLabel && (
                            <div className="bg-white border-2 border-dashed border-rose-100 rounded-2xl p-4 shadow-sm">
                                {!showCancelLabelConfirm ? (
                                    <div className="flex items-center justify-between">
                                        <div className="flex items-center gap-3">
                                            <div className="p-2 bg-rose-50 text-rose-500 rounded-lg">
                                                <Ban size={20} />
                                            </div>
                                            <div>
                                                <h4 className="text-sm font-bold text-gray-800">Cancelar Etiqueta</h4>
                                                <p className="text-xs text-gray-500 text-pretty">A etiqueta foi gerada mas pode ser cancelada caso não tenha sido postada.</p>
                                            </div>
                                        </div>
                                        <button
                                            onClick={() => setShowCancelLabelConfirm(true)}
                                            className="bg-rose-50 text-rose-600 hover:bg-rose-100 px-4 py-2 rounded-xl text-xs font-bold transition-all border border-rose-200"
                                        >
                                            Cancelar Etiqueta
                                        </button>
                                    </div>
                                ) : (
                                    <div className="space-y-3 animate-in fade-in slide-in-from-top-2 duration-300">
                                        <div className="flex items-center gap-2 text-rose-600 mb-1">
                                            <AlertTriangle size={18} />
                                            <h4 className="text-sm font-black uppercase tracking-tight">Confirmar Cancelamento de Etiqueta</h4>
                                        </div>
                                        <textarea
                                            value={cancelLabelReason}
                                            onChange={(event) => setCancelLabelReason(event.target.value)}
                                            placeholder="Descreva o motivo do cancelamento..."
                                            className="w-full text-sm border border-rose-200 rounded-xl p-3 focus:ring-2 focus:ring-rose-500 outline-none min-h-[80px]"
                                        />
                                        <div className="flex justify-end gap-2">
                                            <button
                                                onClick={() => setShowCancelLabelConfirm(false)}
                                                className="px-4 py-2 text-xs font-bold text-gray-500 hover:bg-gray-100 rounded-lg transition-colors"
                                            >
                                                Desistir
                                            </button>
                                            <button
                                                onClick={handleCancelLabel}
                                                disabled={!cancelLabelReason.trim()}
                                                className="bg-rose-600 text-white px-5 py-2 rounded-lg text-xs font-bold shadow-lg shadow-rose-200 transition-all hover:scale-105 active:scale-95 disabled:opacity-50 flex items-center gap-2"
                                            >
                                                <XCircle size={14} />
                                                Confirmar Cancelamento
                                            </button>
                                        </div>
                                    </div>
                                )}
                            </div>
                        )}

                        {/* Gerenciar Envio - Melhor Envio */}
                        {isMelhorEnvio && (
                            <div className="sm:col-span-2 mt-2 pt-4 border-t border-gray-100 space-y-4">
                                <div className="flex items-center justify-between">
                                    <h4 className="text-sm font-bold text-gray-700 flex items-center gap-2">
                        <Truck size={16} className="text-blue-500" />
                                        Gerenciar Envio — Melhor Envio
                                    </h4>
                                </div>

                                {/* Saldo */}
                                <div className="p-3 bg-blue-50 rounded-xl border border-blue-100">
                                    <div className="flex items-center justify-between">
                                        <span className="text-[10px] uppercase font-black text-blue-400 tracking-widest">Saldo da Carteira</span>
                                        <button onClick={() => OrderService.getBalance().then(result => setMeBalance(result.balance)).catch(() => {})} disabled={meBalanceLoading} className="text-xs text-blue-600 hover:text-blue-800 disabled:opacity-50">
                                            {meBalanceLoading ? '...' : 'Atualizar'}
                                        </button>
                                    </div>
                                    <span className="text-lg font-bold text-blue-800">
                                        {meBalance !== null
                                            ? new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(meBalance)
                                            : '—'}
                                    </span>
                                </div>

                                {/* Status e Tracking */}
                                <div className="p-3 bg-indigo-50/50 rounded-lg border border-indigo-100 space-y-2">
                                    <div className="flex items-center justify-between">
                                        <span className="text-[10px] uppercase font-black text-indigo-400 tracking-widest">Status da Etiqueta</span>
                                        <button onClick={async () => {
                                            try {
                                                const result = await OrderService.getTrackingStatus(order.id);
                                                setMeLabelInfo(result);
                                                addToast('Status atualizado!', 'success');
                                            } catch { addToast('Erro ao atualizar status.', 'error'); }
                                        }} className="text-xs text-indigo-600 hover:text-indigo-800 flex items-center gap-1">
                                            <RefreshCcw size={12} /> Atualizar
                                        </button>
                                    </div>
                                    <div className="flex items-center gap-2">
                                        <span className="text-sm font-bold text-indigo-800">{meLabelInfo?.status || '—'}</span>
                                        {meLabelInfo?.trackingCode && (
                                            <span className="font-mono text-xs text-indigo-600 bg-white px-2 py-0.5 rounded border border-indigo-200">{meLabelInfo.trackingCode}</span>
                                        )}
                                    </div>
                                </div>

                                {/* Dados Manuais */}
                                <div className="p-3 bg-white border border-gray-100 rounded-lg space-y-3">
                                    <span className="text-[10px] uppercase font-black text-gray-400 tracking-widest">URL da Etiqueta</span>
                                    <div className="flex items-center gap-2">
                                        <input
                                            type="url"
                                            value={manualLabelUrl}
                                            onChange={event => setManualLabelUrl(event.target.value)}
                                            placeholder="URL da Etiqueta Custom"
                                            className="flex-1 text-xs border border-gray-200 rounded-lg px-2 py-1.5 focus:ring-2 focus:ring-indigo-500 outline-none"
                                        />
                                        <button onClick={handleSaveLabelUrl} className="text-xs bg-indigo-500 hover:bg-indigo-600 text-white font-bold py-1.5 px-3 rounded-lg transition-colors">
                                            Salvar
                                        </button>
                                    </div>
                                    <button onClick={() => handlePrintDace('pdf')} className="text-xs bg-orange-50 hover:bg-orange-100 text-orange-600 font-bold py-1.5 px-3 rounded-lg transition-colors flex items-center gap-1 border border-orange-200">
                                        <Printer size={12} /> Imprimir DACE
                                    </button>
                                </div>

                                {/* Tracking Prompt ao marcar como enviado */}
                                <div className="p-3 bg-amber-50 border border-amber-100 rounded-lg">
                                    <button onClick={handleShipOrder} className="text-xs bg-amber-500 hover:bg-amber-600 text-white font-bold py-1.5 px-3 rounded-lg transition-colors">
                                        Marcar como Enviado
                                    </button>
                                </div>
                            </div>
                        )}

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
                                                Essa ação irá solicitar o estorno integral via Mercado Pago no valor de{' '}
                                                <strong className="text-amber-800">{formatBRL(chargedTotal)}</strong>
                                                {hasInterest ? ' (com juros de parcelamento)' : ''}, devolvido ao cliente.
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
                                    <th className="p-3 font-semibold text-gray-600">SKU</th>
                                    <th className="p-3 font-semibold text-gray-600 text-center">Qtd</th>
                                    <th className="p-3 font-semibold text-gray-600 text-right">Unitário</th>
                                    <th className="p-3 font-semibold text-gray-600 text-right">Subtotal</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-gray-100">
                                {order.items?.map((item, _index) => (
                                    <tr key={_index}>
                                        <td className="p-3">
                                            <div className="flex items-center gap-3">
                                                {(item.productImage && item.productImage.match(/\.(mp4|webm|ogg)$/i)) ? (
                                                    <video src={getImageUrl(item.productImage)} className="w-10 h-10 object-cover rounded-lg border bg-gray-100" muted loop playsInline />
                                                ) : (
                                                    <button type="button" onClick={() => { if (item.productImage) lightbox.open([item.productImage], item.productName || 'Produto'); }} aria-label="Visualizar imagem do produto" className="block focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 rounded-lg">
                                                        <img
                                                            src={getImageUrl(item.productImage)}
                                                            alt={item.productName}
                                                            className="w-10 h-10 object-cover rounded-lg border bg-gray-100"
                                                            onError={(event) => {
                                                                (event.target as HTMLImageElement).src = '/logo.png';
                                                            }}
                                                        />
                                                    </button>
                                                )}
						<div className="min-w-0">
							<span className="font-medium text-gray-800 truncate max-w-[150px] md:max-w-[250px] block" title={item.productName}>
								{item.productName || 'Produto sem nome'}
							</span>
							{(item.color || item.size) && (
								<span className="text-xs text-gray-500 block">
									{[item.color, item.size].filter(Boolean).join(' ')}
								</span>
							)}
						</div>
                                            </div>
                                        </td>
                                        <td className="p-3">
                                            <span className="font-mono text-xs text-indigo-600 bg-indigo-50 px-2 py-1 rounded border border-indigo-100 uppercase">
                                                {item.sku || 'N/A'}
                                            </span>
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
            {/* Tracking Prompt */}
            {showTrackingPrompt && (
                <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/30" onClick={() => setShowTrackingPrompt(false)}>
                    <div className="bg-white rounded-2xl shadow-2xl p-6 max-w-md w-full mx-4 space-y-4" onClick={event => event.stopPropagation()}>
                        <div className="flex items-center gap-2 text-amber-600">
                            <Package size={20} />
                            <h3 className="text-sm font-black uppercase tracking-tight">Marcar como Enviado</h3>
                        </div>
                        <p className="text-sm text-gray-600">
                            Deseja informar um código de rastreio antes de marcar como enviado? (opcional)
                        </p>
                        <input
                            type="text"
                            value={trackingPromptCode}
                            onChange={event => setTrackingPromptCode(event.target.value)}
                            placeholder="Código de Rastreio"
                            className="w-full text-sm border border-gray-200 rounded-lg px-3 py-2 focus:ring-2 focus:ring-indigo-500 outline-none"
                        />
                        <div className="flex justify-end gap-2">
                            <button
                                onClick={() => { setShowTrackingPrompt(false); OrderService.ship(order.id).then(() => { addToast('Pedido marcado como enviado!', 'success'); onClose(); }).catch(() => addToast('Erro ao marcar como enviado.', 'error')); }}
                                className="px-4 py-2 text-xs font-bold text-gray-500 hover:bg-gray-100 rounded-lg transition-colors"
                            >
                                Pular
                            </button>
                            <button
                                onClick={handleTrackingPromptSave}
                                className="bg-indigo-600 text-white px-4 py-2 rounded-lg text-xs font-bold hover:bg-indigo-700 transition-colors flex items-center gap-2"
                            >
                                Salvar e Enviar
                            </button>
                        </div>
                    </div>
    <ProductImageLightbox
      isOpen={lightbox.isOpen}
      images={lightbox.images}
      initialIndex={lightbox.initialIndex}
      title={lightbox.title}
      onClose={lightbox.close}
    />
    {invoiceModalOpen && (
      <InvoiceEmissionModal
        isOpen={invoiceModalOpen}
        sourceType="ORDER"
        sourceId={order.id}
        onClose={() => setInvoiceModalOpen(false)}
        onAuthorized={(invoice) => {
          setInvoiceUrlOverride(`/api/admin/fiscal/invoices/${invoice.id}/danfe`);
          addToast(`NF-e nº ${invoice.invoiceNumber} autorizada.`, 'success');
        }}
      />
    )}
                </div>
            )}
        </BaseModal>
    );
}
