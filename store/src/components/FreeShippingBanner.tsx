import React from 'react';
import { Truck, ChevronRight } from 'lucide-react';

const FreeShippingBanner: React.FC = () => {
  return (
    <div className="w-full bg-gradient-to-r from-[var(--azul-profundo)] to-[var(--azul-profundo)]/90 text-white">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-2.5 flex items-center justify-center flex-wrap gap-x-3 gap-y-1 text-center">
        <div className="flex items-center gap-2">
          <Truck size={18} className="text-[var(--dourado-suave)] shrink-0" />
          <p className="font-lato text-xs sm:text-sm font-medium">
            Frete Grátis para regiões selecionadas com{' '}
            <span className="font-bold text-[var(--dourado-suave)]">J3 Flex</span> ✨
          </p>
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
