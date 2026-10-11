import React, { useEffect, useState } from 'react';
import { Truck, ChevronRight } from 'lucide-react';
import { orderService } from '../services/orderService';

const FreeShippingBanner: React.FC = () => {
  const [threshold, setThreshold] = useState<number | null>(null);

  useEffect(() => {
    orderService.getFreeShippingThreshold().then((result) => {
      setThreshold(result);
    }).catch(() => {
      setThreshold(null);
    });
  }, []);

  const formatBRL = (value: number): string =>
    new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);

  // Sem limite configurado (ou frete grátis desativado via 0), o banner não aparece.
  if (threshold == null || threshold <= 0) {
    return null;
  }

  const message = `Frete Grátis para regiões selecionadas na compra de ${formatBRL(threshold)}`;

  return (
    <div className="w-full bg-[var(--azul-profundo)] text-white">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-2.5 flex items-center justify-center flex-wrap gap-x-3 gap-y-1 text-center">
        <div className="flex items-center gap-2">
          <Truck size={18} className="text-[var(--dourado-suave)] shrink-0" />
          <p className="font-lato text-xs sm:text-sm font-medium">{message}</p>
        </div>
        <a
          href="/politicas-de-envio#consulta-frete"
          className="flex items-center gap-1 font-lato text-xs font-bold uppercase tracking-wider text-[var(--dourado-suave)] hover:underline underline-offset-2 shrink-0"
        >
          Consultar CEP
          <ChevronRight size={14} />
        </a>
      </div>
    </div>
  );
};

export default FreeShippingBanner;
