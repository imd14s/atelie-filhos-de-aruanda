import React, { useEffect, useRef, useState } from 'react';
import { Check, Copy, Sparkles } from 'lucide-react';
import marketingService from '../services/marketingService';
import { CouponStripCoupon } from '../types/marketing';

/** Quantas vezes a frase se repete em cada metade da trilha do marquee. */
const REPEAT = 3;

const currencyFormatter = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

const PublicCouponBanner: React.FC = () => {
  const [coupon, setCoupon] = useState<CouponStripCoupon | null>(null);
  const [loading, setLoading] = useState(true);
  const [copied, setCopied] = useState(false);
  const copiedTimeout = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => () => {
    if (copiedTimeout.current) clearTimeout(copiedTimeout.current);
  }, []);

  const handleCopy = async (code: string) => {
    try {
      await navigator.clipboard.writeText(code);
      setCopied(true);
      if (copiedTimeout.current) clearTimeout(copiedTimeout.current);
      copiedTimeout.current = setTimeout(() => setCopied(false), 2000);
    } catch {
      /* clipboard indisponível — ignora silenciosamente */
    }
  };

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const strip = await marketingService.getCouponStrip();
        if (!cancelled) setCoupon(strip.coupon);
      } catch {
        if (!cancelled) setCoupon(null);
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();
    return () => { cancelled = true; };
  }, []);

  if (loading || !coupon) return null;

  const minPurchase = coupon.minPurchaseValue && coupon.minPurchaseValue > 0
    ? ` em compras acima de ${currencyFormatter.format(coupon.minPurchaseValue)}`
    : '';

  const discountLabel = coupon.discountType === 'PERCENTAGE'
    ? `${coupon.discountValue}%`
    : currencyFormatter.format(coupon.discountValue);

  const phrase = (
    <span className="flex items-center gap-2.5 px-6 shrink-0">
      <Sparkles size={14} className="text-white shrink-0" />
      <span className="font-lato text-xs sm:text-sm font-medium">
        Economize <strong>{discountLabel}</strong> com o cupom{minPurchase}
      </span>
      <button
        type="button"
        onClick={() => handleCopy(coupon.code)}
        title={copied ? 'Copiado!' : 'Clique para copiar'}
        aria-label={`Copiar cupom ${coupon.code}`}
        className="inline-flex items-center gap-1.5 bg-white text-[var(--azul-profundo)] px-2.5 py-0.5 rounded-sm font-bold tracking-[0.15em] text-xs uppercase border border-dashed border-[var(--azul-profundo)]/30 shrink-0 cursor-pointer transition-colors hover:bg-[var(--azul-profundo)] hover:text-white"
      >
        {coupon.code}
        {copied
          ? <Check size={12} className="shrink-0" />
          : <Copy size={12} className="shrink-0" />}
      </button>
    </span>
  );

  // Duas metades idênticas; cada uma ocupa NO MÍNIMO a largura da viewport
  // (min-w-[100vw] + justify-around). A animação translada -50% (uma metade),
  // então a segunda assume exatamente a posição da primeira — loop contínuo
  // sem vão em qualquer largura de tela, com espaçamento uniforme até na emenda.
  const half = (hidden: boolean) => (
    <div className="flex items-center justify-around min-w-[100vw] shrink-0" aria-hidden={hidden}>
      {Array.from({ length: REPEAT }).map((_value, index) => (
        <React.Fragment key={index}>{phrase}</React.Fragment>
      ))}
    </div>
  );

  return (
    <div className="w-full overflow-hidden bg-[var(--dourado-suave)] text-[var(--azul-profundo)]" data-testid="public-coupon-banner">
      <div className="flex w-max items-center whitespace-nowrap py-2 animate-marquee">
        {half(false)}
        {half(true)}
      </div>
    </div>
  );
};

export default PublicCouponBanner;
