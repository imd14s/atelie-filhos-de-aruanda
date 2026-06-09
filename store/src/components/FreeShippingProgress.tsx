import React from 'react';
import { Truck, CheckCircle } from 'lucide-react';
import { ShippingOption } from '../types';
import { J3FLEX_PROVIDER_CODE } from '../utils/shippingUtils';

interface FreeShippingProgressProps {
  subtotal: number;
  freeShippingThreshold: number | null;
  currentShipping?: ShippingOption | null;
}

const formatBRL = (value: number): string =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);

const Wrapper: React.FC<{ children: React.ReactNode }> = ({ children }) => (
  <div className="bg-[var(--dourado-suave)]/5 border border-[var(--dourado-suave)]/20 rounded-sm p-3">
    {children}
  </div>
);

const AchievedFreeShipping: React.FC = () => (
  <Wrapper>
    <div className="flex items-center gap-2">
      <CheckCircle size={16} className="text-green-600 shrink-0" />
      <p className="font-lato text-xs font-bold text-green-600">
        🎉 Você garantiu frete grátis com J3 Flex!
      </p>
    </div>
  </Wrapper>
);

/**
 * Barra de progresso de frete grátis (J3 Flex). O cálculo é feito sobre o
 * subtotal dos produtos versus o valor mínimo (freeShippingThreshold) devolvido
 * pelo backend na cotação. Usada no carrinho/checkout e na página de Políticas
 * de Envio: quando o CEP tem direito mas o carrinho ainda não atingiu o valor,
 * mostra quanto falta + a barra + o gatilho de compra.
 */
const FreeShippingProgress: React.FC<FreeShippingProgressProps> = ({ subtotal, freeShippingThreshold, currentShipping }) => {
  const isJ3FlexSelected = currentShipping?.providerCode === J3FLEX_PROVIDER_CODE;
  const isFreeAlready = isJ3FlexSelected && currentShipping?.free;

  if (freeShippingThreshold && freeShippingThreshold > 0) {
    if (subtotal >= freeShippingThreshold) {
      return <AchievedFreeShipping />;
    }

    const remaining = freeShippingThreshold - subtotal;
    const percent = Math.min((subtotal / freeShippingThreshold) * 100, 100);

    return (
      <Wrapper>
        <div className="space-y-2">
          <div className="flex items-center gap-2">
            <Truck size={16} className="text-[var(--dourado-suave)] shrink-0" />
            <p className="font-lato text-xs text-[var(--azul-profundo)]">
              Faltam apenas <strong>{formatBRL(remaining)}</strong> para você ganhar{' '}
              <strong className="text-[var(--dourado-suave)]">frete grátis</strong> com J3 Flex! 🚚
            </p>
          </div>
          <div className="w-full bg-[var(--azul-profundo)]/10 rounded-full h-2 overflow-hidden">
            <div
              className="bg-[var(--dourado-suave)] h-2 rounded-full transition-all duration-500"
              style={{ width: `${percent}%` }}
            />
          </div>
        </div>
      </Wrapper>
    );
  }

  if (isFreeAlready) {
    return <AchievedFreeShipping />;
  }

  return null;
};

export default FreeShippingProgress;
