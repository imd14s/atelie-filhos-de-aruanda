import api from './api';
import { Coupon } from '../types';
import { CouponStrip, CouponStripCoupon, OutdoorBanner } from '../types/marketing';
import { TENANT_HEADER } from './productService';
import { extractErrorMessage } from './errorUtils';

/**
 * Maps known backend coupon validation messages to friendlier user-facing copy.
 * The backend already returns pt-BR text, but some phrasings are too terse or
 * technical for end users. When no mapping exists, the original message is
 * preserved so we never lose context.
 * @param backendMessage - Raw message returned by the backend
 * @returns Friendlier pt-BR message
 */
const friendlyCouponMessage = (backendMessage: string | undefined | null): string => {
  if (!backendMessage) return 'Não foi possível aplicar este cupom.';
  const trimmed = backendMessage.trim();
  const messageMap: Record<string, string> = {
    'Código de cupom é obrigatório': 'Digite o código do cupom.',
    'Este cupom expirou.': 'Este cupom expirou e não pode mais ser usado.',
    'Este cupom atingiu o limite de uso.': 'Este cupom não está mais disponível.',
    'Este cupom é exclusivo.': 'Este cupom não está disponível para você.',
    'Criadores não podem usar seus próprios cupons.': 'Você não pode usar seu próprio cupom.',
    'Este cupom requer assinatura ativa.': 'Este cupom é exclusivo para assinantes ativos.',
    'Você atingiu o limite de uso deste cupom.': 'Você já usou este cupom o número máximo de vezes.',
    'Este cupom é válido apenas para produtos específicos.': 'Este cupom só vale para produtos específicos.',
    'Este cupom não é válido para os produtos no seu carrinho.': 'Este cupom não pode ser aplicado aos produtos do seu carrinho.',
  };
  if (messageMap[trimmed]) return messageMap[trimmed];
  if (trimmed.startsWith('Valor mínimo para este cupom')) {
    return trimmed.replace('Valor mínimo para este cupom:', 'Compra mínima para este cupom:');
  }
  if (trimmed.startsWith('Desconto excede o limite máximo de')) {
    return 'O desconto deste cupom ultrapassa o limite permitido para o subtotal do seu carrinho.';
  }
  return trimmed;
};

/**
 * Normalizes a raw coupon object from the backend API into the frontend Coupon interface.
 * The backend CouponResponseDTO uses different field names (discountValue, discountType,
 * minPurchaseAmount, validFrom, expiresAt) than the frontend expects (value, type,
 * minPurchaseValue, startDate, endDate). Also coerces numeric fields to Number.
 * @param rawData - Raw coupon object from the backend API response
 * @returns Normalized Coupon object matching the frontend interface
 */
const normalizeCoupon = (rawData: Record<string, unknown>): Coupon => ({
  id: String(rawData.id || ''),
  code: String(rawData.code || ''),
  discountType: (rawData.discountType as Coupon['discountType']) || 'FIXED_AMOUNT',
  type: (rawData.type as Coupon['type']) || (rawData.discountType as Coupon['type']) || undefined,
  value: Number(rawData.value ?? rawData.discountValue) || 0,
  minPurchase: Number(rawData.minPurchase ?? rawData.minPurchaseAmount) || undefined,
  minPurchaseValue: Number(rawData.minPurchaseValue ?? rawData.minPurchaseAmount) || undefined,
  active: Boolean(rawData.active),
  endDate: rawData.endDate ? String(rawData.endDate) : rawData.expiresAt ? String(rawData.expiresAt) : undefined,
  startDate: rawData.startDate ? String(rawData.startDate) : rawData.validFrom ? String(rawData.validFrom) : undefined,
  validProductIds: Array.isArray(rawData.validProductIds) ? rawData.validProductIds as string[] : undefined,
  isPublic: rawData.isPublic === true || rawData.isPublic === 'true',
  usageLimitPerUser: Number(rawData.usageLimitPerUser) || undefined,
  usageCount: Number(rawData.usageCount) || undefined,
});

/**
 * Marketing Service - Coupons and newsletter management
 * Handles coupons, newsletter subscriptions and promotions
 */
const marketingService = {
  /**
   * Subscribes to newsletter
   * Requires authenticated user (Bearer token needed)
   */
  subscribeNewsletter: async (): Promise<void> => {
    try {
      await api.post('/newsletter/subscriptions', {}, { headers: TENANT_HEADER });
    } catch (error: unknown) {
      console.error('[marketingService] Error subscribing to newsletter:', error);
      throw new Error(extractErrorMessage(error, 'Erro ao assinar newsletter. Tente novamente.'));
    }
  },

  /**
   * Unsubscribes from newsletter
   * Requires authenticated user (Bearer token needed)
   */
  unsubscribeNewsletter: async (): Promise<void> => {
    try {
      await api.delete('/newsletter/subscriptions', { headers: TENANT_HEADER });
    } catch (error: unknown) {
      console.error('[marketingService] Error unsubscribing from newsletter:', error);
      throw new Error(extractErrorMessage(error, 'Erro ao cancelar assinatura da newsletter. Tente novamente.'));
    }
  },

  /**
   * Validates a coupon code against the backend API.
   * The backend returns a CouponValidationResponse wrapper: { valid, message, coupon, discountAmount, finalTotal }.
   * Two failure paths must surface a friendly pt-BR error to the user:
   * - HTTP 4xx/5xx (e.g. coupon not found → 404 with RFC 7807 detail).
   * - HTTP 200 with `valid:false` (axios does not throw on 200, so we inspect the payload).
   * @param code          - Coupon code
   * @param _userId       - User ID (unused - backend extracts from JWT when logged; undefined for guests)
   * @param cartTotal     - Cart total (sent as "total" to backend)
   * @param productIds    - Optional product IDs (sent as "items" to backend)
   * @param paymentMethod - Optional payment method ("pix" or "card") — determines cap (30% vs 25%)
   * @param customerEmail - Optional checkout e-mail. Required for guests: the backend
   *                        uses it as the per-user identity for the "1x per user" limit.
   * @returns Promise with validated and normalized Coupon object
   * @throws Error with a friendly pt-BR message when the backend rejects the coupon
   */
  validateCoupon: async (code: string, _userId: string | undefined, cartTotal: number, productIds?: string[], paymentMethod?: string, customerEmail?: string): Promise<Coupon> => {
    try {
      const payload: Record<string, unknown> = {
        code,
        total: cartTotal,
        items: productIds || [],
        paymentMethod: paymentMethod || null
      };
      // Guests have no JWT: the checkout e-mail is the identity that applies the
      // coupon usage limit. Omitted for logged users so the payload stays the same.
      if (customerEmail) {
        payload.customerEmail = customerEmail;
      }
      const response = await api.post('/catalog/coupons/validations', payload, { headers: TENANT_HEADER });
      const wrapper = response.data;
      if (wrapper && wrapper.valid === false) {
        throw new Error(friendlyCouponMessage(wrapper.message));
      }
      if (!wrapper || !wrapper.coupon) {
        throw new Error('Não foi possível aplicar este cupom.');
      }
      return normalizeCoupon(wrapper.coupon);
    } catch (error: unknown) {
      console.error('[marketingService] Error validating coupon:', error);
      const message = friendlyCouponMessage(extractErrorMessage(error, 'Cupom inválido ou expirado.'));
      throw new Error(message);
    }
  },

  /**
   * Fetches available coupons for authenticated user.
   * Backend returns a Spring Page, so we extract the content array.
   * Each coupon is normalized to match the frontend Coupon interface.
   * @returns Promise with list of available and normalized coupons
   */
  getAvailableCoupons: async (): Promise<Coupon[]> => {
    try {
      const response = await api.get('/catalog/coupons/me', {
        headers: TENANT_HEADER
      });
      const rawCoupons: unknown[] = response.data.content || [];
      return rawCoupons.map((rawCoupon) => normalizeCoupon(rawCoupon as Record<string, unknown>));
    } catch (error: unknown) {
      console.error('[marketingService] Error fetching coupons:', error);
      throw new Error(extractErrorMessage(error, 'Erro ao buscar cupons disponíveis.'));
    }
  },

  /**
   * Fetches the coupon strip curated by the administrator.
   * The strip is the promotional banner shown at the top of every store page.
   * The backend returns null when the strip is disabled or has no coupon selected.
   * @returns Promise with the strip state (coupon is null when nothing is displayed)
   */
  getCouponStrip: async (): Promise<CouponStrip> => {
    try {
      const response = await api.get('/catalog/coupons/strip', {
        headers: TENANT_HEADER
      });
      const rawData = (response.data ?? {}) as Record<string, unknown>;
      const rawCoupon = rawData.coupon as Record<string, unknown> | null | undefined;
      if (!rawCoupon) {
        return { enabled: rawData.enabled === true, coupon: null };
      }
      return {
        enabled: rawData.enabled === true,
        coupon: {
          id: String(rawCoupon.id ?? ''),
          code: String(rawCoupon.code ?? ''),
          discountType: (rawCoupon.discountType as CouponStripCoupon['discountType']) ?? 'FIXED',
          discountValue: Number(rawCoupon.discountValue ?? 0),
          minPurchaseValue: rawCoupon.minPurchaseValue !== undefined && rawCoupon.minPurchaseValue !== null
            ? Number(rawCoupon.minPurchaseValue)
            : undefined,
          expiresAt: rawCoupon.expiresAt ? String(rawCoupon.expiresAt) : undefined
        }
      };
    } catch (error: unknown) {
      console.error('[marketingService] Error fetching the coupon strip:', error);
      return { enabled: false, coupon: null };
    }
  },

  /**
   * Busca os banners do outdoor cadastrados pelo administrador.
   * O outdoor só aparece quando há ao menos um banner salvo; falhas de rede
   * nunca impeçam a Home de carregar.
   * @returns Lista de banners na ordem de exibição (vazia quando não há nenhum)
   */
  getOutdoorBanners: async (): Promise<OutdoorBanner[]> => {
    try {
      const response = await api.get('/home/outdoor', { headers: TENANT_HEADER });
      return Array.isArray(response.data) ? (response.data as OutdoorBanner[]) : [];
    } catch (error: unknown) {
      console.error('[marketingService] Error fetching outdoor banners:', error);
      return [];
    }
  }
};

export default marketingService;
