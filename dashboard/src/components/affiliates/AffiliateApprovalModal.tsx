import { useState } from 'react';
import { AlertCircle, CheckCircle2 } from 'lucide-react';
import BaseModal from '../ui/BaseModal';
import Button from '../ui/Button';
import type { Affiliate, AffiliateApprovalRequest } from '../../types/affiliate';

interface AffiliateApprovalModalProps {
  isOpen: boolean;
  onClose: () => void;
  affiliate: Affiliate | null;
  onApprove: (_id: string, _request: AffiliateApprovalRequest) => Promise<void>;
}

/**
 * AffiliateApprovalModal Component
 * Modal for approving pending affiliates with commission and coupon configuration
 */
export function AffiliateApprovalModal({
  isOpen,
  onClose,
  affiliate,
  onApprove,
}: AffiliateApprovalModalProps) {
  const [commissionRate, setCommissionRate] = useState(10);
  const [couponDiscount, setCouponDiscount] = useState(5);
  const [couponCode, setCouponCode] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);

  /**
   * Resets form to default values
   */
  const resetForm = () => {
    setCommissionRate(10);
    setCouponDiscount(5);
    setCouponCode('');
    setError(null);
  };

  /**
   * Handles modal close
   */
  const handleClose = () => {
    resetForm();
    onClose();
  };

  /**
   * Handles form submission
   */
  const handleSubmit = async () => {
    if (!affiliate) return;

    // Validation
    if (commissionRate < 1 || commissionRate > 50) {
      setError('A taxa de comissão deve estar entre 1% e 50%');
      return;
    }

    if (couponDiscount < 1 || couponDiscount > 30) {
      setError('O desconto do cupom deve estar entre 1% e 30%');
      return;
    }

    try {
      setLoading(true);
      setError(null);
      await onApprove(affiliate.id, {
        affiliateId: affiliate.id,
        commissionRate,
        couponDiscountPercentage: couponDiscount,
        couponCode: couponCode || undefined,
      });
      handleClose();
    } catch (exception) {
      setError('Erro ao aprovar afiliado. Tente novamente.');
      console.error('Error approving affiliate:', exception);
    } finally {
      setLoading(false);
    }
  };

  if (!affiliate) return null;

  return (
    <BaseModal isOpen={isOpen} onClose={handleClose} title="Aprovar Afiliado" maxWidth="max-w-lg">
      <div className="space-y-6">
        {/* Affiliate Info */}
        <div className="bg-indigo-50 rounded-lg p-4">
          <div className="flex items-start gap-3">
            <CheckCircle2 className="text-indigo-600 mt-0.5" size={20} />
            <div>
              <p className="font-medium text-gray-800">{affiliate.name || 'Nome não disponível'}</p>
              <p className="text-sm text-gray-600">{affiliate.email || 'Email não disponível'}</p>
              <p className="text-sm text-indigo-700 mt-1">
                Código: <span className="font-mono font-bold">{affiliate.code}</span>
              </p>
            </div>
          </div>
        </div>

        {/* Commission Configuration */}
        <div>
          <label htmlFor="commission-rate" className="block text-sm font-medium text-gray-700 mb-2">
            Taxa de Comissão (%)
          </label>
          <input
            id="commission-rate"
            type="number"
            min="1"
            max="50"
            value={commissionRate}
            onChange={(event) => setCommissionRate(Number(event.target.value))}
            className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
          />
          <p className="mt-1 text-xs text-gray-500">
            Percentual que o afiliado receberá sobre cada venda realizada com seu cupom.
            Valor padrão: 10%
          </p>
        </div>

      {/* Coupon Discount Configuration */}
      <div>
        <label htmlFor="coupon-discount" className="block text-sm font-medium text-gray-700 mb-2">
          Desconto do Cupom (%)
        </label>
        <input
          id="coupon-discount"
          type="number"
          min="1"
          max="30"
          step="0.5"
          value={couponDiscount}
          onChange={(event) => setCouponDiscount(Number(event.target.value))}
          className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
        />
        <p className="mt-1 text-xs text-gray-500">
          Percentual de desconto que será aplicado aos clientes que usarem o cupom do afiliado.
        </p>
      </div>

      {/* Coupon Code */}
      <div>
        <label className="block text-sm font-medium text-gray-700 mb-2">
          Código do Cupom
        </label>
        <input
          type="text"
          value={couponCode}
          onChange={(event) => setCouponCode(event.target.value)}
          placeholder="Ex: AFILIADO10"
          className="w-full px-4 py-2 border border-gray-200 rounded-lg focus:outline-none focus:ring-2 focus:ring-indigo-500"
        />
        <p className="mt-1 text-xs text-gray-500">
          Código do cupom que será gerado para o afiliado.
        </p>
      </div>

        {/* Preview */}
        <div className="bg-gray-50 rounded-lg p-4">
          <p className="text-sm font-medium text-gray-700 mb-2">Prévia da configuração:</p>
          <div className="space-y-2 text-sm">
            <div className="flex justify-between">
              <span className="text-gray-600">Comissão do afiliado:</span>
              <span className="font-medium text-gray-800">{commissionRate}%</span>
            </div>
            <div className="flex justify-between">
              <span className="text-gray-600">Desconto para clientes:</span>
              <span className="font-medium text-gray-800">{couponDiscount}%</span>
            </div>
            <div className="flex justify-between border-t pt-2 mt-2">
              <span className="text-gray-600">Exemplo (compra de R$ 100,00):</span>
            </div>
            <div className="flex justify-between text-xs text-gray-500">
              <span>Cliente paga:</span>
              <span>R$ {(100 * (1 - couponDiscount / 100)).toFixed(2)}</span>
            </div>
            <div className="flex justify-between text-xs text-gray-500">
              <span>Afiliado recebe:</span>
              <span className="text-green-600 font-medium">
                R$ {(100 * (1 - couponDiscount / 100) * (commissionRate / 100)).toFixed(2)}
              </span>
            </div>
          </div>
        </div>

        {/* Error Message */}
        {error && (
          <div className="flex items-center gap-2 bg-red-50 border border-red-200 rounded-lg p-3 text-red-700">
            <AlertCircle size={18} />
            <p className="text-sm">{error}</p>
          </div>
        )}

        {/* Actions */}
        <div className="flex gap-3 justify-end">
          <Button variant="secondary" onClick={handleClose} disabled={loading}>
            Cancelar
          </Button>
          <Button variant="primary" onClick={handleSubmit} isLoading={loading}>
            Aprovar Afiliado
          </Button>
        </div>
      </div>
    </BaseModal>
  );
}
