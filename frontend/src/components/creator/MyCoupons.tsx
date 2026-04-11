import React, { useState } from 'react';
import { Copy, Share2, Check, TrendingUp } from 'lucide-react';
import { AffiliateCoupon } from '../../types/affiliateCoupon';
import { formatPercentage } from '../../utils/affiliateFormatters';

/**
 * Props do componente MyCoupons
 */
interface MyCouponsProps {
  coupon: AffiliateCoupon | null;
  loading: boolean;
  error: string | null;
  onShare: () => void;
}

/**
 * Componente de Gestão de Cupons do Affiliate
 * Exibe e gerencia o cupom único do afiliado
 */
export const MyCoupons: React.FC<MyCouponsProps> = ({
  coupon,
  loading,
  error,
  onShare,
}) => {
  const [copied, setCopied] = useState<boolean>(false);

  const handleCopy = async () => {
    if (!coupon?.code) return;

    try {
      await navigator.clipboard.writeText(coupon.code);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch (err) {
      console.error('Erro ao copiar:', err);
    }
  };

  const handleShare = () => {
    if (onShare) {
      onShare();
    }
  };

  if (loading) {
    return (
      <div className="animate-pulse">
        <div className="h-40 bg-gray-200 rounded-lg"></div>
      </div>
    );
  }

  if (error) {
    return (
      <div className="bg-red-50 border border-red-200 rounded-lg p-4 text-red-800">
        <p>Erro ao carregar cupom: {error}</p>
      </div>
    );
  }

  if (!coupon) {
    return (
      <div className="bg-blue-50 border border-blue-200 rounded-lg p-6 text-center">
        <p className="text-blue-800 font-medium">Nenhum cupom disponível</p>
        <p className="text-blue-600 text-sm mt-2">
          Seu cupom será exibido aqui assim que for aprovado pelo admin.
        </p>
      </div>
    );
  }

  const usagePercentage = coupon.usageLimit > 0 
    ? ((coupon.usageCount || 0) / coupon.usageLimit) * 100 
    : 0;

  return (
    <div className="bg-white rounded-lg shadow-sm border border-gray-100 p-6">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-lg font-bold text-gray-800">Seu Cupom de Afiliado</h3>
        {!coupon.active && (
          <span className="bg-red-100 text-red-800 text-xs px-2 py-1 rounded-full font-medium">
            Inativo
          </span>
        )}
      </div>

      {/* Código do Cupom */}
      <div className="bg-gradient-to-r from-blue-50 to-blue-100 border-2 border-blue-200 rounded-lg p-4 mb-4">
        <div className="flex items-center justify-between">
          <div>
            <p className="text-sm text-blue-600 mb-1">Código do cupom</p>
            <p className="text-2xl font-mono font-bold text-blue-800">{coupon.code}</p>
          </div>
          <button
            onClick={handleCopy}
            className="p-2 bg-white rounded-full shadow-sm hover:bg-blue-50 transition-colors"
            aria-label="Copiar código"
          >
            {copied ? (
              <Check size={20} className="text-green-500" />
            ) : (
              <Copy size={20} className="text-blue-500" />
            )}
          </button>
        </div>
      </div>

      {/* Informações do Cupom */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mb-4">
        <div className="bg-gray-50 p-3 rounded-lg">
          <p className="text-xs text-gray-500">Desconto</p>
          <p className="text-lg font-bold text-gray-800">
            {formatPercentage(coupon.discountPercentage)}
          </p>
        </div>
        <div className="bg-gray-50 p-3 rounded-lg">
          <p className="text-xs text-gray-500">Status</p>
          <p className={`text-lg font-bold ${coupon.active ? 'text-green-600' : 'text-red-600'}`}>
            {coupon.active ? 'Ativo' : 'Inativo'}
          </p>
        </div>
        <div className="bg-gray-50 p-3 rounded-lg">
          <p className="text-xs text-gray-500">Usos</p>
          <p className="text-lg font-bold text-gray-800">
            {coupon.usageCount} / {coupon.usageLimit || '∞'}
          </p>
        </div>
      </div>

      {/* Barra de Progresso de Uso */}
      {coupon.usageLimit > 0 && (
        <div className="mb-4">
          <div className="flex justify-between text-xs text-gray-500 mb-1">
            <span>Progresso de uso</span>
            <span>{usagePercentage.toFixed(0)}%</span>
          </div>
          <div className="w-full bg-gray-200 rounded-full h-2">
            <div
              className="bg-blue-500 h-2 rounded-full transition-all"
              style={{ width: `${Math.min(usagePercentage, 100)}%` }}
            ></div>
          </div>
        </div>
      )}

      {/* Botão de Compartilhar */}
      <button
        onClick={handleShare}
        className="w-full bg-blue-500 text-white py-3 rounded-lg font-bold hover:bg-blue-600 transition-colors flex items-center justify-center gap-2"
      >
        <Share2 size={18} />
        Compartilhar Cupom
      </button>

      <p className="text-xs text-gray-500 text-center mt-2">
        Compartilhe seu cupom com seus seguidores e ganhe comissão sobre as vendas!
      </p>
    </div>
  );
};

export default MyCoupons;
