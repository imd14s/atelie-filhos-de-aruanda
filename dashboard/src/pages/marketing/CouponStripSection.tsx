import { Trash2, GripVertical, Ticket } from 'lucide-react';
import type { CouponStrip } from '../../types/marketing';

interface CouponStripSectionProps {
    strip: CouponStrip;
    loading: boolean;
    saving: boolean;
    draggingCouponId: string | null;
    onRemove: () => void;
    onDrop: (event: React.DragEvent<HTMLDivElement>) => void;
    onStripDragStart: () => void;
    onDragEnd: () => void;
}

/**
 * Area da faixa de cupom da loja. Exibe o cupom selecionado pelo administrador
 * e permite remove-lo (lixeira) ou arrastar de volta para a listagem.
 * @param props - Estado da faixa e callbacks de interacao.
 * @returns Area da faixa de cupom (lista com no maximo um cupom).
 */
export function CouponStripSection({
    strip,
    loading,
    saving,
    draggingCouponId,
    onRemove,
    onDrop,
    onStripDragStart,
    onDragEnd
}: CouponStripSectionProps) {
    const coupon = strip.coupon;

    return (
        <div
            data-testid="coupon-strip-section"
            onDragOver={event => event.preventDefault()}
            onDrop={onDrop}
            className={`rounded-xl border-2 border-dashed p-4 transition-colors ${draggingCouponId ? 'border-indigo-400 bg-indigo-50/40' : 'border-gray-200 bg-white'}`}
        >
            <div className="flex items-center justify-between mb-3">
                <div>
                    <h2 className="text-sm font-semibold text-gray-700">Faixa de cupom da loja</h2>
                    <p className="text-xs text-gray-500">
                        Arraste um cupom da listagem para cá ou use o botão + na coluna de ações. Apenas um cupom pode ser exibido.
                    </p>
                </div>
                {saving && <span className="text-xs text-gray-400">Salvando...</span>}
            </div>

            {loading ? (
                <div className="p-4 text-center text-sm text-gray-500">Carregando a faixa de cupom...</div>
            ) : !coupon ? (
                <div
                    data-testid="coupon-strip-empty"
                    className="p-6 text-center text-gray-400 flex flex-col items-center"
                >
                    <Ticket size={32} className="mb-2 text-gray-200" />
                    <p className="text-sm">Nenhum cupom na faixa. Escolha um cupom para exibir na loja.</p>
                </div>
            ) : (
                <ul className="divide-y divide-gray-100 border border-gray-100 rounded-lg overflow-hidden">
                    <li
                        data-testid="coupon-strip-row"
                        draggable
                        onDragStart={onStripDragStart}
                        onDragEnd={onDragEnd}
                        className="flex items-center justify-between gap-4 p-3 bg-white"
                    >
                        <div className="flex items-center gap-3 min-w-0">
                            <GripVertical size={16} className="text-gray-300 shrink-0" aria-hidden="true" />
                            <span className="font-mono font-bold text-indigo-700">{coupon.code}</span>
                            <span className="text-sm text-gray-600">
                                {coupon.discountType === 'PERCENTAGE'
                                    ? `${coupon.discountValue}%`
                                    : `R$ ${coupon.discountValue.toFixed(2)}`}
                            </span>
                            {coupon.expiresAt && (
                                <span className="text-xs text-gray-400">
                                    Válido até {new Date(coupon.expiresAt).toLocaleDateString('pt-BR')}
                                </span>
                            )}
                        </div>
                        <div className="flex items-center gap-2">
                            <button
                                type="button"
                                onClick={onRemove}
                                title="Remover da faixa de cupom"
                                aria-label={`Remover o cupom ${coupon.code} da faixa de cupom`}
                                data-testid="coupon-strip-remove"
                                className="p-1 text-gray-400 hover:text-red-600 transition"
                            >
                                <Trash2 size={18} />
                            </button>
                        </div>
                    </li>
                </ul>
            )}
        </div>
    );
}
