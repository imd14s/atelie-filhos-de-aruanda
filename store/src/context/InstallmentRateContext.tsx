/* eslint-disable react-refresh/only-export-components */
import React, { createContext, useContext, useState, useEffect, ReactNode } from 'react';
import { configService } from '../services/orderService';
import { DEFAULT_INSTALLMENT_PAYMENT_METHOD } from '../utils/installmentUtils';

/**
 * Valor de referência usado no probe de parcelamento. Precisa ser alto o
 * suficiente para que o Mercado Pago efetivamente ofereça 3x (respeita o valor
 * mínimo por parcela). A taxa devolvida é percentual, então independe do valor;
 * usamos 300 (= 100 por parcela) apenas para extrair a taxa com segurança.
 */
const REFERENCE_AMOUNT = 300;

interface InstallmentRateContextType {
  /** Taxa de financiamento de 3x como fração (ex.: 0.10 = 10% sobre o preço). 0 = sem juros. null = indisponível/desconhecida. */
  rate3x: number | null;
  loading: boolean;
}

const InstallmentRateContext = createContext<InstallmentRateContextType | undefined>(undefined);

/**
 * Busca, UMA única vez por sessão, a taxa de parcelamento em 3x do Mercado Pago
 * a partir do endpoint de installments (mesma fonte usada no checkout). A taxa
 * é derivada do dinheiro real devolvido (total_amount / valor de referência),
 * evitando qualquer suposição sobre a semântica de installment_rate.
 * Expõe a taxa via contexto para que cada ProductCard compute o valor de 3x
 * localmente, sem disparar uma chamada de rede por card no grid.
 */
export const InstallmentRateProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
  const [rate3x, setRate3x] = useState<number | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;

    const probeRate = async () => {
      try {
        // Sem BIN no probe global, consulta por um payment_method_id de crédito
        // padrão (a API do MP exige bin OU payment_method_id).
        const responses = await configService.getInstallments(REFERENCE_AMOUNT, undefined, DEFAULT_INSTALLMENT_PAYMENT_METHOD);
        const payerCosts = responses?.[0]?.payer_costs ?? [];
        const option3x = payerCosts.find(option => option.installments === 3);

        if (cancelled) return;

        if (!option3x) {
          setRate3x(null);
          return;
        }

        const rate = option3x.total_amount / REFERENCE_AMOUNT - 1;
        setRate3x(rate > 0 ? rate : 0);
      } catch {
        if (!cancelled) setRate3x(null);
      } finally {
        if (!cancelled) setLoading(false);
      }
    };

    probeRate();
    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <InstallmentRateContext.Provider value={{ rate3x, loading }}>
      {children}
    </InstallmentRateContext.Provider>
  );
};

/**
 * Hook para consumir a taxa de 3x. Retorna { rate3x, loading } sem lançar erro
 * quando usado fora do provider (degrada para rate3x=null), pois o ProductCard
 * é renderizado em múltiplos contextos e a parcela é apenas informativa.
 * @returns objeto com a taxa de 3x (fração ou null) e o estado de carregamento.
 */
export const useInstallmentRate = (): InstallmentRateContextType => {
  const context = useContext(InstallmentRateContext);
  if (context === undefined) {
    return { rate3x: null, loading: false };
  }
  return context;
};
