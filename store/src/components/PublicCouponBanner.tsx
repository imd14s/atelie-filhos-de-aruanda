import React, { useEffect, useState } from 'react';
import { Sparkles } from 'lucide-react';
import marketingService from '../services/marketingService';
import { Coupon } from '../types';

const PublicCouponBanner: React.FC = () => {
  const [coupon, setCoupon] = useState<Coupon | null>(null);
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

  if (loading || !coupon) return null;

  return (
    <div className="w-full bg-gradient-to-r from-[var(--dourado-suave)] to-amber-400 text-[var(--azul-profundo)]">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-2 flex items-center justify-center flex-wrap gap-x-2.5 gap-y-1 text-center">
        <Sparkles size={16} className="text-white shrink-0" />
        <p className="font-lato text-xs sm:text-sm font-medium">
          Economize <strong>{coupon.value}%</strong> com o cupom
          {coupon.minPurchaseValue && coupon.minPurchaseValue > 0 && (
            <> em compras acima de {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(coupon.minPurchaseValue)}</>
          )}
        </p>
        <span className="inline-flex items-center bg-white text-[var(--azul-profundo)] px-2.5 py-0.5 rounded-sm font-bold tracking-[0.15em] text-xs uppercase border border-dashed border-[var(--azul-profundo)]/30 shadow-sm">
          {coupon.code}
        </span>
      </div>
    </div>
  );
};

export default PublicCouponBanner;
