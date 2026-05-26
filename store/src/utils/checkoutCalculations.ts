import { Coupon } from '../types';

/**
 * Pure functions for the checkout summary math. Extracted from CheckoutPage so
 * the front-end calculation matches the backend (OrderService.createOrder) and
 * stays independently testable.
 *
 * Rules in sync with backend:
 *   - Coupon discount: percentage uses subtotal (or validProducts subtotal when
 *     the coupon restricts products); fixed type uses the raw coupon value.
 *   - PIX discount: 5% (configurable) applied on top of cupom — base = subtotal - couponDiscount.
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
 * Computes the PIX discount, accumulating with the coupon. The base is
 * (subtotal - couponDiscount), mirroring the backend rule so the displayed
 * total matches what MP actually charges. Returns 0 when method is not PIX,
 * the user is not authenticated, or the percent is non-positive.
 *
 * @param subtotal           cart subtotal (sum of item.price * quantity)
 * @param couponDiscount     coupon discount already calculated
 * @param paymentMethod      'pix' or 'card'
 * @param pixDiscountPercent percent configured by the backend (0 disables)
 * @param userAuthenticated  true if the customer is logged in
 * @returns PIX discount in BRL
 */
export function calculatePixDiscount(
  subtotal: number,
  couponDiscount: number,
  paymentMethod: string,
  pixDiscountPercent: number,
  userAuthenticated: boolean,
): number {
  if (!userAuthenticated) return 0;
  if (paymentMethod !== 'pix') return 0;
  if (!pixDiscountPercent || pixDiscountPercent <= 0) return 0;
  const base = Math.max(0, subtotal - couponDiscount);
  return base * (pixDiscountPercent / 100);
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
