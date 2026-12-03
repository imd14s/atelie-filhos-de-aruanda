import { Coupon } from '../types';

/**
 * Pure functions for the checkout summary math. Extracted from CheckoutPage so
 * the front-end calculation matches the backend (OrderService.createOrder) and
 * stays independently testable.
 *
 * Rules in sync with backend:
 *   - Coupon discount: percentage uses subtotal (or validProducts subtotal when
 *     the coupon restricts products); fixed type uses the raw coupon value.
 *   - PIX discount: 5% (configurable) summed with cupom — base = full subtotal
 *     (discounts are additive, e.g. cupom 25% + PIX 5% = 30% of subtotal).
 *   - Total: max(0, subtotal + shipping - couponDiscount - pixDiscount).
 */

export interface CartItemForTotals {
  id: string;
  price: number;
  quantity: number;
}

/**
 * Computes the coupon discount for the current cart.
 * @param cart        cart items (id + price + quantity)
 * @param appliedCoupon  the coupon currently applied, or null
 * @returns the coupon discount value in BRL (0 when no coupon applies)
 */
export function calculateCouponDiscount(cart: CartItemForTotals[], appliedCoupon: Coupon | null): number {
  if (!appliedCoupon) return 0;
  const couponValue = Number(appliedCoupon.value) || 0;
  const isPercentage = appliedCoupon.type === 'PERCENTAGE' || appliedCoupon.discountType === 'PERCENTAGE';
  if (!isPercentage) {
    return couponValue;
  }
  const subtotal = cart.reduce((accumulated, item) => accumulated + (Number(item.price) || 0) * item.quantity, 0);
  const validIds = appliedCoupon.validProductIds;
  const discountBase = (validIds && validIds.length > 0)
    ? cart.filter(item => validIds.includes(item.id))
        .reduce((accumulated, item) => accumulated + (Number(item.price) || 0) * item.quantity, 0)
    : subtotal;
  return discountBase * (couponValue / 100);
}

/**
 * Computes the PIX discount, summed with the coupon. The base is the full
 * subtotal (the discounts are additive, not compounded), mirroring the backend
 * rule so the displayed total matches what MP actually charges. Returns 0 when
 * the method is not PIX, the buyer is not eligible, or the percent is non-positive.
 *
 * The PIX discount is universal since guest checkout: both logged users and
 * visitors are eligible, so callers pass `true` for `pixDiscountEligible`.
 *
 * @param subtotal           cart subtotal (sum of item.price * quantity)
 * @param paymentMethod      'pix' or 'card'
 * @param pixDiscountPercent percent configured by the backend (0 disables)
 * @param pixDiscountEligible true when the buyer is eligible for the PIX discount
 * @returns PIX discount in BRL
 */
export function calculatePixDiscount(
  subtotal: number,
  paymentMethod: string,
  pixDiscountPercent: number,
  pixDiscountEligible: boolean,
): number {
  if (!pixDiscountEligible) return 0;
  if (paymentMethod !== 'pix') return 0;
  if (!pixDiscountPercent || pixDiscountPercent <= 0) return 0;
  return subtotal * (pixDiscountPercent / 100);
}

/**
 * Computes the final total shown in the checkout summary.
 * Floored at zero so coupons that exceed the cart never produce a negative value.
 *
 * @param subtotal        cart subtotal (sum of item.price * quantity)
 * @param shippingPrice   selected shipping option price (0 when none)
 * @param couponDiscount  coupon discount in BRL
 * @param pixDiscount     PIX discount in BRL
 * @returns the total to be charged
 */
export function calculateFinalTotal(
  subtotal: number,
  shippingPrice: number,
  couponDiscount: number,
  pixDiscount: number,
): number {
  return Math.max(0, subtotal + shippingPrice - couponDiscount - pixDiscount);
}

/**
 * Computes the installment interest amount for a selected installment option.
 * Returns 0 if no interest (à vista or installment_rate = 0), otherwise the
 * difference between the installment total_amount and the base total.
 *
 * @param baseTotal the checkout total WITHOUT interest (subtotal + shipping - discounts)
 * @param selectedInstallment the number of installments selected by the user
 * @param installmentOptions array of InstallmentOption from MP API (payer_costs)
 * @returns the interest amount in BRL (0 when no interest)
 */
export function calculateInstallmentInterest(
  baseTotal: number,
  selectedInstallment: number | null,
  installmentOptions: { installments: number; total_amount: number; installment_rate?: number }[],
): number {
  if (!selectedInstallment || !installmentOptions || installmentOptions.length === 0) return 0;
  const option = installmentOptions.find(item => item.installments === selectedInstallment);
  if (!option) return 0;
  return Math.max(0, option.total_amount - baseTotal);
}
