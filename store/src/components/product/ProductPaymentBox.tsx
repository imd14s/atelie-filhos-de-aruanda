import React, { useState } from 'react';
import { ChevronDown } from 'lucide-react';
import { InstallmentOption } from '../../types';
// Ícones empacotados pelo Vite (hash no nome) — garantem que sobem com o bundle,
// em vez de depender de /public e do fallback SPA do Nginx (que devolvia index.html → ícone quebrado).
import visaIcon from '../../assets/payments/visa.svg';
import mastercardIcon from '../../assets/payments/mastercard.svg';
import mercadoPagoIcon from '../../assets/payments/mercadopago.svg';
import pixIcon from '../../assets/payments/pix.svg';

interface ProductPaymentBoxProps {
  /** Opções de parcelamento (payer_costs do Mercado Pago) já carregadas pela ProductPage. */
  installments: InstallmentOption[];
  /** Indica se as parcelas ainda estão sendo carregadas. */
  loading: boolean;
  /** Se o Pix está ativo como meio de pagamento. */
  pixActive: boolean;
  /** Valor à vista no Pix (já com desconto aplicado). */
  pixAmount: number;
  /** Percentual de desconto do Pix (0 quando não há). */
  pixDiscountPercent: number;
}

/**
 * Formata um valor numérico como moeda BRL.
 * @param value valor em reais.
 * @returns string no formato "R$ 0,00".
 */
const formatBRL = (value: number): string =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);

/**
 * Caixa de formas de pagamento da página do produto. Mostra as bandeiras
 * aceitas, um acordeão inline com as parcelas (com/sem juros) e a linha de Pix
 * à vista com desconto. Não dispara requisições — consome dados já carregados.
 * @returns o bloco de pagamento estilizado com a identidade do site.
 */
const ProductPaymentBox: React.FC<ProductPaymentBoxProps> = ({
  installments,
  loading,
  pixActive,
  pixAmount,
  pixDiscountPercent,
}) => {
  const [expanded, setExpanded] = useState(false);
  const maxInstallments = installments.length > 0 ? installments[installments.length - 1].installments : 0;
  const hasInstallments = installments.length > 0;

  return (
    <div
      data-testid="product-payment-box"
      className="rounded-sm border border-gray-100 bg-white divide-y divide-gray-100"
    >
      {/* Cartão de crédito + acordeão de parcelas */}
      <div className="p-4">
        <button
          type="button"
          onClick={() => setExpanded(prev => !prev)}
          aria-expanded={expanded}
          data-testid="installments-toggle"
          aria-label="Ver opções de parcelamento no cartão de crédito"
          disabled={loading || !hasInstallments}
          className="flex w-full items-center justify-between gap-3 disabled:cursor-default"
        >
          <span className="flex items-center gap-2">
            <img src={visaIcon} alt="Visa" className="h-5 w-auto" loading="lazy" />
            <img src={mastercardIcon} alt="Mastercard" className="h-5 w-auto" loading="lazy" />
            <span className="font-lato text-sm text-[var(--azul-profundo)]">
              {maxInstallments > 1 ? `Cartão em até ${maxInstallments}x` : 'Cartão de crédito'}
            </span>
          </span>

          {loading ? (
            <span className="h-3 w-16 animate-pulse rounded bg-gray-100" aria-hidden="true" />
          ) : hasInstallments ? (
            <span className="flex items-center gap-1 font-lato text-xs font-bold text-[#3483fa]">
              Parcelas
              <ChevronDown size={14} className={`transition-transform ${expanded ? 'rotate-180' : ''}`} />
            </span>
          ) : null}
        </button>

        {expanded && hasInstallments && (
          <ul
            data-testid="installments-list"
            className="mt-3 divide-y divide-gray-50 overflow-hidden rounded-sm bg-gray-50/40"
          >
            {installments.map(option => (
              <li key={option.installments} className="flex items-center justify-between px-3 py-2">
                <span className="font-lato text-sm text-[var(--azul-profundo)]">
                  <span className="font-bold">{option.installments}x</span> de {formatBRL(option.installment_amount)}
                </span>
                {option.installment_rate === 0 ? (
                  <span className="font-lato text-[10px] font-bold uppercase tracking-wide text-emerald-600">
                    sem juros
                  </span>
                ) : (
                  <span className="font-lato text-[10px] text-gray-400">
                    total {formatBRL(option.total_amount)}
                  </span>
                )}
              </li>
            ))}
          </ul>
        )}
      </div>

      {/* Mercado Pago */}
      <div className="flex items-center gap-2 p-4">
        <img src={mercadoPagoIcon} alt="Mercado Pago" className="h-5 w-auto" loading="lazy" />
        <span className="font-lato text-sm text-[var(--azul-profundo)]">Mercado Pago</span>
      </div>

      {/* Pix à vista */}
      {pixActive && (
        <div className="flex items-center justify-between p-4">
          <span className="flex items-center gap-2">
            <img src={pixIcon} alt="Pix" className="h-5 w-auto" loading="lazy" />
            <span className="font-lato text-sm text-[var(--azul-profundo)]">Pix à vista</span>
          </span>
          <span className="flex items-center gap-2">
            {pixDiscountPercent > 0 && (
              <span className="rounded-full bg-emerald-600 px-2 py-0.5 font-lato text-[10px] font-bold uppercase text-white">
                -{pixDiscountPercent}%
              </span>
            )}
            <span className="font-lato text-sm font-bold text-emerald-600">{formatBRL(pixAmount)}</span>
          </span>
        </div>
      )}
    </div>
  );
};

export default ProductPaymentBox;
