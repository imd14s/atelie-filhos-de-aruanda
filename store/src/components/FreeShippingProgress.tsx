import React from 'react';
import { Truck, CheckCircle, ShoppingBag } from 'lucide-react';
import { ShippingOption } from '../types';
import { J3FLEX_PROVIDER_CODE } from '../utils/shippingUtils';

interface FreeShippingProgressProps {
  subtotal: number;
  freeShippingThreshold: number | null;
  currentShipping?: ShippingOption | null;
}

const formatBRL = (value: number): string =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);

const FreeShippingProgress: React.FC<FreeShippingProgressProps> = ({ subtotal, freeShippingThreshold, currentShipping }) => {
  const isJ3FlexSelected = currentShipping?.providerCode === J3FLEX_PROVIDER_CODE;
  const isFreeAlready = isJ3FlexSelected && currentShipping?.free;

  if (freeShippingThreshold && freeShippingThreshold > 0) {
    const isFree = subtotal >= freeShippingThreshold;
    const remaining = freeShippingThreshold - subtotal;
    const percent = Math.min((subtotal / freeShippingThreshold) * 100, 100);

    return (
      <div className="bg-[var(--dourado-suave)]/5 border border-[var(--dourado-suave)]/20 rounded-sm p-3">
        {isFree ? (
          <div className="flex items-center gap-2">
            <CheckCircle size={16} className="text-green-600 shrink-0" />
            <p className="font-lato text-xs font-bold text-green-600">
              Seu pedido já tem frete grátis garantido com J3 Flex! 🎉
            </p>
          </div>
        ) : (
          <div className="space-y-2">
            <div className="flex items-center gap-2">
              <Truck size={16} className="text-[var(--dourado-suave)] shrink-0" />
              <p className="font-lato text-xs text-[var(--azul-profundo)]">
                Faltam <strong>{formatBRL(remaining)}</strong> para garantir frete grátis com J3 Flex ✨
              </p>
            </div>
            <div className="w-full bg-gray-200 rounded-full h-1.5 overflow-hidden">
              <div
                className="bg-[var(--dourado-suave)] h-1.5 rounded-full transition-all duration-500"
                style={{ width: `${percent}%` }}
              />
            </div>
          </div>
        )}
      </div>
    );
  }

  if (isFreeAlready) {
    return (
      <div className="bg-[var(--dourado-suave)]/5 border border-[var(--dourado-suave)]/20 rounded-sm p-3">
        <div className="flex items-center gap-2">
          <CheckCircle size={16} className="text-green-600 shrink-0" />
          <p className="font-lato text-xs font-bold text-green-600">
            Seu pedido já tem frete grátis garantido com J3 Flex! 🎉
          </p>
        </div>
      </div>
    );
  }

  if (isJ3FlexSelected) {
    return (
      <div className="bg-[var(--dourado-suave)]/5 border border-[var(--dourado-suave)]/20 rounded-sm p-3">
        <div className="flex items-center gap-2">
          <ShoppingBag size={16} className="text-[var(--dourado-suave)] shrink-0" />
          <p className="font-lato text-xs text-[var(--azul-profundo)]">
            Adicione mais produtos ao carrinho para garantir <strong>frete grátis</strong> com J3 Flex ✨
          </p>
        </div>
      </div>
    );
  }

  return null;
};

export default FreeShippingProgress;
