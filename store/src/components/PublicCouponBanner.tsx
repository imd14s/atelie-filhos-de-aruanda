import React, { useEffect, useState } from 'react';
import { Percent, X } from 'lucide-react';
import marketingService from '../services/marketingService';
import { Coupon } from '../types';

const PublicCouponBanner: React.FC = () => {
  const [coupon, setCoupon] = useState<Coupon | null>(null);
  const [dismissed, setDismissed] = useState(false);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const best = await marketingService.getBestPublicCoupon();
        if (!cancelled) setCoupon(best);
      } catch {
        if (!cancelled) setCoupon(null);
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => { cancelled = true; };
  }, []);

  if (loading || !coupon || dismissed) return null;

  return (
    <div className="w-full bg-gradient-to-r from-[var(--dourado-suave)] to-amber-400 text-[var(--azul-profundo)]">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-2.5 flex items-center justify-between flex-wrap gap-2">
        <div className="flex items-center gap-2">
          <Percent size={18} className="text-white shrink-0" />
          <p className="font-lato text-xs sm:text-sm font-medium">
            Economize <strong>{coupon.value}%</strong> com o cupom{' '}
            <span className="inline-block bg-white/80 text-[var(--azul-profundo)] px-2 py-0.5 rounded-sm font-bold tracking-wider text-xs uppercase">
              {coupon.code}
            </span>
            {coupon.minPurchaseValue && coupon.minPurchaseValue > 0 && (
              <> em compras acima de {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(coupon.minPurchaseValue)}</>
            )}{' '}
            ✨
          </p>
        </div>
        <button
          type="button"
          onClick={() => setDismissed(true)}
          className="text-[var(--azul-profundo)]/70 hover:text-[var(--azul-profundo)] transition-colors shrink-0"
          aria-label="Fechar banner de cupom"
        >
          <X size={16} />
        </button>
      </div>
    </div>
  );
};

export default PublicCouponBanner;
