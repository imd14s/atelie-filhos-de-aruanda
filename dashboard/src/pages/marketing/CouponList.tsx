import { useCallback, useEffect, useState } from 'react';
import { Ticket, Plus, Trash2, ToggleLeft, ToggleRight, Edit2, GripVertical } from 'lucide-react';
import { MarketingService } from '../../services/MarketingService';
import type { Coupon, CreateCouponDTO, CouponStrip } from '../../types/marketing';
import { useToast } from '../../context/ToastContext';
import { CouponModal } from './CouponModal';
import { CouponStripSection } from './CouponStripSection';

type DragSource = { type: 'coupon' | 'strip'; id: string } | null;

const currencyFormatter = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

/**
 * Formats the usage counter of a coupon, showing "ilimitado" when the coupon
 * has no total usage limit.
 * @param coupon - Coupon whose usage should be formatted.
 * @returns Human readable usage text.
 */
const formatUsage = (coupon: Coupon): string => {
    if (coupon.usageLimit === null || coupon.usageLimit === undefined) {
        return `${coupon.usageCount} / ilimitado`;
    }
    return `${coupon.usageCount} / ${coupon.usageLimit}`;
};

export function CouponList() {
    const [coupons, setCoupons] = useState<Coupon[]>([]);
    const [strip, setStrip] = useState<CouponStrip>({ enabled: false, coupon: null });
    const [loading, setLoading] = useState(true);
    const [loadingStrip, setLoadingStrip] = useState(true);
    const [savingStrip, setSavingStrip] = useState(false);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [selectedCoupon, setSelectedCoupon] = useState<Coupon | null>(null);
    const [dragSource, setDragSource] = useState<DragSource>(null);
    const { addToast } = useToast();

    /**
     * Loads the coupon list from the backend.
     * Expects: void.
     * Returns: void - Updates the coupons state.
     */
    const loadCoupons = useCallback(async () => {
        try {
            setLoading(true);
            const data = await MarketingService.getCoupons();
            setCoupons(data);
        } catch (error) {
            console.error('Erro ao carregar cupons', error);
            addToast('Erro ao carregar os cupons.', 'error');
        } finally {
            setLoading(false);
        }
    }, [addToast]);

    /**
     * Loads the coupon strip state from the backend.
     * Expects: void.
     * Returns: void - Updates the strip state.
     */
    const loadStrip = useCallback(async () => {
        try {
            setLoadingStrip(true);
            const data = await MarketingService.getCouponStrip();
            setStrip(data);
        } catch (error) {
            console.error('Erro ao carregar a faixa de cupom', error);
            addToast('Erro ao carregar a faixa de cupom.', 'error');
        } finally {
            setLoadingStrip(false);
        }
    }, [addToast]);

    useEffect(() => {
        loadCoupons();
        loadStrip();
    }, [loadCoupons, loadStrip]);

    const handleOpenCreate = () => {
        setSelectedCoupon(null);
        setIsModalOpen(true);
    };

    const handleOpenEdit = (coupon: Coupon) => {
        setSelectedCoupon(coupon);
        setIsModalOpen(true);
    };

    const handleSave = async (couponDto: CreateCouponDTO) => {
        const payload = {
            code: couponDto.code,
            type: couponDto.type as 'PERCENTAGE' | 'FIXED',
            value: couponDto.value,
            minPurchaseValue: couponDto.minPurchaseValue,
            maxUsage: couponDto.maxUsage,
            usageLimitPerUser: couponDto.usageLimitPerUser,
            expiresAt: couponDto.expiresAt,
            active: couponDto.active,
            isPublic: couponDto.isPublic,
            requiresSubscription: couponDto.requiresSubscription,
            validProductIds: couponDto.validProductIds
        };
        if (selectedCoupon) {
            await MarketingService.updateCoupon(selectedCoupon.id, payload);
        } else {
            await MarketingService.createCoupon(payload);
        }
        await loadCoupons();
    };

    const handleToggle = async (id: string, currentStatus: boolean) => {
        try {
            await MarketingService.toggleCoupon(id, !currentStatus);
            setCoupons(prev => prev.map(coupon => coupon.id === id ? { ...coupon, active: !currentStatus } : coupon));
        } catch {
            alert('Erro ao alterar status');
        }
    };

    const handleDelete = async (id: string) => {
        if (!confirm('Excluir este cupom?')) return;
        try {
            await MarketingService.deleteCoupon(id);
            setCoupons(prev => prev.filter(coupon => coupon.id !== id));
        } catch {
            alert('Erro ao excluir');
        }
    };

    /**
     * Persists the coupon strip state on the backend with an optimistic update.
     * @param enabled - Whether the strip must be visible on the store.
     * @param couponId - Coupon selected for the strip or null to clear it.
     * @returns Promise<void> - Updates the strip state with the server response.
     */
    const persistStrip = async (enabled: boolean, couponId: string | null) => {
        setSavingStrip(true);
        const selected = couponId ? coupons.find(coupon => coupon.id === couponId) : undefined;
        setStrip({
            enabled,
            coupon: selected ? {
                id: selected.id,
                code: selected.code,
                discountType: selected.discountType,
                discountValue: selected.discountValue,
                minPurchaseValue: selected.minPurchaseAmount,
                expiresAt: selected.expiresAt
            } : null
        });
        try {
            const saved = await MarketingService.updateCouponStrip(enabled, couponId);
            setStrip(saved);
        } catch (error) {
            console.error('Erro ao salvar a faixa de cupom', error);
            addToast('Não foi possível salvar a faixa de cupom. O estado foi recarregado.', 'error');
            await loadStrip();
        } finally {
            setSavingStrip(false);
        }
    };

    /**
     * Turns the coupon strip on or off. Turning it off clears the selection.
     * @returns void - Persists the new strip state.
     */
    const handleToggleStrip = () => {
        const nextEnabled = !strip.enabled;
        persistStrip(nextEnabled, null);
        addToast(nextEnabled ? 'Faixa de cupom ativada.' : 'Faixa de cupom desativada.', 'success');
    };

    /**
     * Adds a coupon to the strip, replacing the coupon previously selected.
     * @param coupon - Coupon to display on the store banner.
     * @returns void - Persists the new strip state.
     */
    const handleAddToStrip = (coupon: Coupon) => {
        if (!strip.enabled) return;
        persistStrip(true, coupon.id);
        addToast(`Cupom ${coupon.code} adicionado à faixa.`, 'success');
    };

    /**
     * Removes the coupon currently selected for the strip.
     * @returns void - Persists the new strip state.
     */
    const handleRemoveFromStrip = () => {
        persistStrip(strip.enabled, null);
        addToast('Cupom removido da faixa.', 'success');
    };

    /**
     * Handles the drop over the coupon strip area: adds the dragged coupon.
     * @param event - The drop event.
     * @returns void - Persists the new strip state.
     */
    const handleDropOnStrip = (event: React.DragEvent<HTMLDivElement>) => {
        event.preventDefault();
        if (dragSource && dragSource.type === 'coupon') {
            const coupon = coupons.find(item => item.id === dragSource.id);
            if (coupon) {
                handleAddToStrip(coupon);
            }
        }
        setDragSource(null);
    };

    return (
        <div className="space-y-6">
            <div className="flex flex-col md:flex-row md:items-center md:justify-between gap-4">
                <div>
                    <h1 className="text-2xl font-bold text-gray-800">Cupons de Desconto</h1>
                    <p className="text-gray-500">Crie campanhas promocionais</p>
                </div>
                <div className="flex flex-wrap items-center gap-2 sm:gap-3">
                    <button
                        type="button"
                        role="switch"
                        aria-checked={strip.enabled}
                        aria-label="Ativar faixa de cupom na loja"
                        onClick={handleToggleStrip}
                        disabled={savingStrip}
                        data-testid="strip-toggle"
                        className="flex w-full items-center justify-center gap-2 px-3 py-2 rounded-lg border border-gray-200 bg-white text-sm text-gray-700 hover:bg-gray-50 transition disabled:opacity-60 sm:w-auto"
                    >
                        {strip.enabled
                            ? <ToggleRight size={24} className="text-indigo-600" />
                            : <ToggleLeft size={24} className="text-gray-300" />}
                        Faixa de cupom
                    </button>
                    <button
                        onClick={handleOpenCreate}
                        className="flex w-full items-center justify-center gap-2 bg-indigo-600 text-white px-4 py-2 rounded-lg hover:bg-indigo-700 transition sm:w-auto"
                    >
                        <Plus size={20} />
                        Criar Cupom
                    </button>
                </div>
            </div>

            {strip.enabled && (
                <CouponStripSection
                    strip={strip}
                    loading={loadingStrip}
                    saving={savingStrip}
                    draggingCouponId={dragSource?.type === 'coupon' ? dragSource.id : null}
                    onRemove={handleRemoveFromStrip}
                    onDrop={handleDropOnStrip}
                    onStripDragStart={() => setDragSource(strip.coupon ? { type: 'strip', id: strip.coupon.id } : null)}
                    onDragEnd={() => setDragSource(null)}
                />
            )}

            <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-x-auto">
                {loading ? (
                    <div className="p-8 text-center text-gray-500">Carregando cupons...</div>
                ) : coupons.length === 0 ? (
                    <div className="p-12 text-center text-gray-400 flex flex-col items-center">
                        <Ticket size={48} className="mb-4 text-gray-200" />
                        <p>Nenhum cupom ativo no momento.</p>
                    </div>
                ) : (
                    <table className="w-full min-w-[720px] text-left">
                        <thead className="bg-gray-50 border-b">
                            <tr>
                                <th className="p-4 text-sm font-semibold text-gray-600">Código</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Desconto</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Usos</th>
                                <th className="p-4 text-sm font-semibold text-gray-600">Status</th>
                                <th className="p-4 text-sm font-semibold text-gray-600 text-right">Ações</th>
                            </tr>
                        </thead>
                        <tbody
                            data-testid="coupon-table-body"
                            className="divide-y divide-gray-100"
                            onDragOver={event => event.preventDefault()}
                            onDrop={event => {
                                event.preventDefault();
                                if (dragSource && dragSource.type === 'strip') {
                                    handleRemoveFromStrip();
                                }
                                setDragSource(null);
                            }}
                        >
                            {coupons.length === 0 ? (
                                <tr>
                                    <td colSpan={5} className="p-8 text-center text-gray-500 italic">
                                        Nenhum cupom cadastrado.
                                    </td>
                                </tr>
                            ) : (
                                coupons.map((coupon) => (
                                    <tr
                                        key={coupon.id}
                                        data-testid="coupon-row"
                                        draggable
                                        onDragStart={() => setDragSource({ type: 'coupon', id: coupon.id })}
                                        onDragEnd={() => setDragSource(null)}
                                        className={`hover:bg-gray-50 transition ${dragSource?.id === coupon.id ? 'opacity-50' : ''}`}
                                    >
                                        <td className="p-4 font-mono font-bold text-indigo-700">
                                            <span className="flex items-center gap-2">
                                                <GripVertical size={14} className="text-gray-300" aria-hidden="true" />
                                                {coupon.code}
                                            </span>
                                        </td>
                                        <td className="p-4 text-gray-700">
                                            {coupon.discountType === 'PERCENTAGE' ? `${coupon.discountValue}%` : currencyFormatter.format(coupon.discountValue)}
                                        </td>
                                        <td className="p-4 text-sm text-gray-500">{formatUsage(coupon)}</td>
                                        <td className="p-4">
                                            <button onClick={() => handleToggle(coupon.id, coupon.active)} className="text-indigo-600">
                                                {coupon.active ? <ToggleRight size={24} /> : <ToggleLeft size={24} className="text-gray-300" />}
                                            </button>
                                        </td>
                                        <td className="p-4 text-right">
                                            <div className="flex justify-end gap-2">
                                                {strip.enabled && (
                                                    <button
                                                        onClick={() => handleAddToStrip(coupon)}
                                                        className="p-1 text-gray-400 hover:text-indigo-600 transition"
                                                        title="Adicionar à faixa de cupom"
                                                        aria-label={`Adicionar o cupom ${coupon.code} à faixa de cupom`}
                                                        data-testid="coupon-add-to-strip"
                                                    >
                                                        <Plus size={18} />
                                                    </button>
                                                )}
                                                <button
                                                    onClick={() => handleOpenEdit(coupon)}
                                                    className="p-1 text-gray-400 hover:text-indigo-600 transition"
                                                    title="Editar"
                                                >
                                                    <Edit2 size={18} />
                                                </button>
                                                <button
                                                    onClick={() => handleDelete(coupon.id)}
                                                    className="p-1 text-gray-400 hover:text-red-600 transition"
                                                    title="Excluir"
                                                >
                                                    <Trash2 size={18} />
                                                </button>
                                            </div>
                                        </td>
                                    </tr>
                                ))
                            )}
                        </tbody>
                    </table>
                )}
            </div>

      <CouponModal
        isOpen={isModalOpen}
        onClose={() => setIsModalOpen(false)}
        onSave={handleSave}
        initialData={selectedCoupon ? {
          code: selectedCoupon.code,
          type: selectedCoupon.discountType,
          value: selectedCoupon.discountValue,
          minPurchaseValue: selectedCoupon.minPurchaseAmount,
          maxUsage: selectedCoupon.usageLimit,
          usageLimit: selectedCoupon.usageLimit,
          usageLimitPerUser: selectedCoupon.usageLimitPerUser,
          expiresAt: selectedCoupon.expiresAt,
          active: selectedCoupon.active,
          isPublic: selectedCoupon.isPublic,
          requiresSubscription: selectedCoupon.requiresSubscription,
          validProductIds: selectedCoupon.validProductIds
        } : undefined}
      />
        </div>
    );
}
