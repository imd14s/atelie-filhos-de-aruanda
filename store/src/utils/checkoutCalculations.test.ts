import {
  calculateCouponDiscount,
  calculateFinalTotal,
  calculatePixDiscount,
  calculateInstallmentInterest,
  CartItemForTotals,
} from './checkoutCalculations';
import { Coupon } from '../types';

/**
 * The user-reported bug: subtotal 120, coupon BEMVINDO50 (25%), shipping 8.90,
 * PIX 5%. Backend was charging R$ 90 (ignoring shipping and PIX). After the
 * fix, the front and back must agree on R$ 94.40:
 *   couponDiscount = 120 * 25% = 30
 *   pixDiscount    = (120 - 30) * 5% = 4.50
 *   total          = 120 + 8.90 - 30 - 4.50 = 94.40
 */
describe('checkoutCalculations', () => {
  const cart: CartItemForTotals[] = [
    { id: 'item-A', price: 60, quantity: 2 },
  ];

  const percentageCoupon = (value: number): Coupon => ({
    id: 'c1',
    code: 'TEST',
    discountType: 'PERCENTAGE',
    type: 'PERCENTAGE',
    value,
    active: true,
  });

  const fixedCoupon = (value: number): Coupon => ({
    id: 'c2',
    code: 'FIXED',
    discountType: 'FIXED_AMOUNT',
    type: 'FIXED_AMOUNT',
    value,
    active: true,
  });

  describe('calculateCouponDiscount', () => {
    it('returns 0 when no coupon is applied', () => {
      expect(calculateCouponDiscount(cart, null)).toBe(0);
    });

    it('applies a percentage coupon over the full subtotal by default', () => {
      // 120 * 25% = 30
      expect(calculateCouponDiscount(cart, percentageCoupon(25))).toBe(30);
    });

    it('applies a fixed coupon as the literal value', () => {
      expect(calculateCouponDiscount(cart, fixedCoupon(15))).toBe(15);
    });

    it('restricts the percentage base when validProductIds is set', () => {
      const restricted: Coupon = {
        ...percentageCoupon(50),
        validProductIds: ['other-id'],
      };
      // No matching items → discountBase = 0 → discount = 0
      expect(calculateCouponDiscount(cart, restricted)).toBe(0);
    });
  });

  describe('calculatePixDiscount', () => {
    it('returns 0 when user is not authenticated', () => {
      expect(calculatePixDiscount(120, 0, 'pix', 5, false)).toBe(0);
    });

    it('returns 0 when payment method is not pix', () => {
      expect(calculatePixDiscount(120, 0, 'card', 5, true)).toBe(0);
    });

    it('returns 0 when pixDiscountPercent is 0 or negative', () => {
      expect(calculatePixDiscount(120, 0, 'pix', 0, true)).toBe(0);
      expect(calculatePixDiscount(120, 0, 'pix', -3, true)).toBe(0);
    });

    it('applies 5% over the subtotal when there is no coupon', () => {
      // 120 * 5% = 6
      expect(calculatePixDiscount(120, 0, 'pix', 5, true)).toBe(6);
    });

    it('applies 5% over (subtotal - coupon) when a coupon is active (acumulativo)', () => {
      // (120 - 30) * 5% = 4.50  ← cenário reportado pelo usuário
      expect(calculatePixDiscount(120, 30, 'pix', 5, true)).toBeCloseTo(4.5, 5);
    });

    it('floors the base at zero when coupon exceeds subtotal', () => {
      expect(calculatePixDiscount(50, 100, 'pix', 5, true)).toBe(0);
    });
  });

  describe('calculateFinalTotal', () => {
    it('sums subtotal + shipping minus both discounts', () => {
      // Cenário do usuário: 120 + 8.90 - 30 - 4.50 = 94.40
      expect(calculateFinalTotal(120, 8.9, 30, 4.5)).toBeCloseTo(94.4, 5);
    });

    it('never goes below zero', () => {
      expect(calculateFinalTotal(50, 0, 100, 0)).toBe(0);
    });

    it('treats missing shipping as 0', () => {
      expect(calculateFinalTotal(120, 0, 30, 4.5)).toBeCloseTo(85.5, 5);
    });
  });

  describe('integration scenario from the bug report', () => {
    it('subtotal 120 + cupom 25% + frete 8.90 + PIX 5% acumulativo = 94.40', () => {
      const subtotal = cart.reduce((totalSum, item) => totalSum + item.price * item.quantity, 0);
      const couponDiscount = calculateCouponDiscount(cart, percentageCoupon(25));
      const pixDiscount = calculatePixDiscount(subtotal, couponDiscount, 'pix', 5, true);
      const total = calculateFinalTotal(subtotal, 8.9, couponDiscount, pixDiscount);

      expect(subtotal).toBe(120);
      expect(couponDiscount).toBe(30);
      expect(pixDiscount).toBeCloseTo(4.5, 5);
      expect(total).toBeCloseTo(94.4, 5);
    });

    it('matches the front summary line items: coupon -30, PIX -4.50, total 94.40', () => {
      const subtotal = 120;
      const couponDiscount = calculateCouponDiscount(cart, percentageCoupon(25));
      const pixDiscount = calculatePixDiscount(subtotal, couponDiscount, 'pix', 5, true);
      expect(`-${couponDiscount.toFixed(2)}`).toBe('-30.00');
      expect(`-${pixDiscount.toFixed(2)}`).toBe('-4.50');
      expect(calculateFinalTotal(subtotal, 8.9, couponDiscount, pixDiscount).toFixed(2)).toBe('94.40');
    });
  });

  describe('calculateInstallmentInterest', () => {
    const options = [
      { installments: 1, installment_amount: 100, total_amount: 100, recommended_message: '1x R$ 100,00', installment_rate: 0 },
      { installments: 3, installment_amount: 33.33, total_amount: 100, recommended_message: '3x R$ 33,33 sem juros', installment_rate: 0 },
      { installments: 6, installment_amount: 18.50, total_amount: 111, recommended_message: '6x R$ 18,50', installment_rate: 11 },
      { installments: 12, installment_amount: 10.50, total_amount: 126, recommended_message: '12x R$ 10,50', installment_rate: 26 },
    ];

    it('returns 0 when selectedInstallment is null', () => {
      expect(calculateInstallmentInterest(100, null, options)).toBe(0);
    });

    it('returns 0 when installmentOptions is empty', () => {
      expect(calculateInstallmentInterest(100, 1, [])).toBe(0);
    });

    it('returns 0 for interest-free installment (1x)', () => {
      expect(calculateInstallmentInterest(100, 1, options)).toBe(0);
    });

    it('returns 0 for interest-free installment (3x sem juros)', () => {
      expect(calculateInstallmentInterest(100, 3, options)).toBe(0);
    });

    it('calculates interest for 6x with juros', () => {
      // total_amount = 111, base = 100 → interest = 11
      expect(calculateInstallmentInterest(100, 6, options)).toBe(11);
    });

    it('calculates interest for 12x with juros', () => {
      // total_amount = 126, base = 100 → interest = 26
      expect(calculateInstallmentInterest(100, 12, options)).toBe(26);
    });

    it('returns 0 when selected installment is not found in options', () => {
      expect(calculateInstallmentInterest(100, 24, options)).toBe(0);
    });

    it('never returns negative (floors at 0)', () => {
      // Edge case: if somehow total_amount < baseTotal (shouldn't happen)
      const weirdOptions = [{ installments: 1, installment_amount: 90, total_amount: 90, recommended_message: '1x R$ 90,00', installment_rate: 0 }];
      expect(calculateInstallmentInterest(100, 1, weirdOptions)).toBe(0);
    });

    it('calculates interest on top of a base total with shipping and discounts', () => {
      // Real scenario: baseTotal = 94.40 (subtotal 120 + frete 8.90 - cupom 30 - pix 4.50)
      // 12x parcelas: total_amount = 94.40 * 1.26 = 118.944
      const realOptions = [
        { installments: 1, installment_amount: 94.40, total_amount: 94.40, recommended_message: '1x R$ 94,40', installment_rate: 0 },
        { installments: 12, installment_amount: 9.91, total_amount: 118.94, recommended_message: '12x R$ 9,91', installment_rate: 26 },
      ];
      const interest = calculateInstallmentInterest(94.40, 12, realOptions);
      expect(interest).toBeCloseTo(24.54, 1);
    });
  });
});
