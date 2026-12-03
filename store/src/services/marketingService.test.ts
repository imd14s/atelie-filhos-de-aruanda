import api from './api';
import marketingService from './marketingService';

jest.mock('./productService', () => ({
  TENANT_HEADER: { 'X-Tenant-ID': 'default' },
}));

const mockPost = api.post as jest.Mock;

describe('marketingService.validateCoupon', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('should extract coupon from CouponValidationResponse wrapper and normalize discountValue to value', async () => {
    mockPost.mockResolvedValue({
      data: {
        valid: true,
        message: 'Cupom válido.',
        coupon: {
          id: 'c1',
          code: 'PROMO10',
          discountType: 'PERCENTAGE',
          discountValue: 10,
          minPurchaseAmount: 50,
          validFrom: '2026-01-01T00:00:00',
          expiresAt: '2026-12-31T23:59:59',
          active: true,
          usageLimit: 100,
          usageCount: 5,
          usageLimitPerUser: 1,
          isPublic: true,
          requiresSubscription: false,
        },
        discountAmount: 10,
        finalTotal: 90,
      },
    });

    const result = await marketingService.validateCoupon('PROMO10', 'user1', 100, []);

    expect(result.value).toBe(10);
    expect(result.discountType).toBe('PERCENTAGE');
    expect(result.code).toBe('PROMO10');
    expect(result.active).toBe(true);
    expect(result.startDate).toBe('2026-01-01T00:00:00');
    expect(result.endDate).toBe('2026-12-31T23:59:59');
    expect(result.minPurchaseValue).toBe(50);
  });

  it('should handle FIXED_AMOUNT coupon with discountValue as string from backend', async () => {
    mockPost.mockResolvedValue({
      data: {
        valid: true,
        message: 'Cupom válido.',
        coupon: {
          id: 'c2',
          code: 'FLAT5',
          discountType: 'FIXED',
          discountValue: '5.00',
          active: true,
        },
        discountAmount: 5,
        finalTotal: 95,
      },
    });

    const result = await marketingService.validateCoupon('FLAT5', 'user1', 100);

    expect(result.value).toBe(5);
    expect(result.discountType).toBe('FIXED');
  });

  it('should throw friendly error when wrapper has no coupon field', async () => {
    // Contract: /catalog/coupons/validations always returns a CouponValidationResponse wrapper.
    // If the wrapper has neither `valid:false` nor a `coupon` object, treat it as an unexpected
    // shape and surface a friendly error instead of silently returning an empty coupon (which
    // was the root cause of the "0% discount" bug).
    mockPost.mockResolvedValue({
      data: {
        id: 'c3',
        code: 'DIRECT',
        discountType: 'PERCENTAGE',
        discountValue: 15,
        active: true,
      },
    });

    await expect(marketingService.validateCoupon('DIRECT', 'user1', 100))
      .rejects.toThrow('Não foi possível aplicar este cupom.');
  });

  it('should normalize type from discountType when type is absent', async () => {
    mockPost.mockResolvedValue({
      data: {
        valid: true,
        message: 'Cupom válido.',
        coupon: {
          id: 'c4',
          code: 'PERC20',
          discountType: 'PERCENTAGE',
          discountValue: 20,
          active: true,
        },
        discountAmount: 20,
        finalTotal: 80,
      },
    });

    const result = await marketingService.validateCoupon('PERC20', 'user1', 100);

    expect(result.type).toBe('PERCENTAGE');
    expect(result.discountType).toBe('PERCENTAGE');
  });

  it('should return value 0 when discountValue is null/undefined', async () => {
    mockPost.mockResolvedValue({
      data: {
        valid: true,
        message: 'Cupom válido.',
        coupon: {
          id: 'c5',
          code: 'BROKEN',
          discountType: 'FIXED_AMOUNT',
          active: true,
        },
        discountAmount: 0,
        finalTotal: 100,
      },
    });

    const result = await marketingService.validateCoupon('BROKEN', 'user1', 100);

    expect(result.value).toBe(0);
  });

  it('should map expiresAt to endDate and validFrom to startDate', async () => {
    mockPost.mockResolvedValue({
      data: {
        valid: true,
        message: 'Cupom válido.',
        coupon: {
          id: 'c6',
          code: 'DATEMAP',
          discountType: 'PERCENTAGE',
          discountValue: 5,
          validFrom: '2026-06-01T00:00:00',
          expiresAt: '2026-12-01T00:00:00',
          active: true,
        },
        discountAmount: 5,
        finalTotal: 95,
      },
    });

    const result = await marketingService.validateCoupon('DATEMAP', 'user1', 100);

    expect(result.startDate).toBe('2026-06-01T00:00:00');
    expect(result.endDate).toBe('2026-12-01T00:00:00');
  });

  it('should pass paymentMethod to the backend and surface friendly cap exceeded message', async () => {
    mockPost.mockResolvedValue({
      data: {
        valid: false,
        message: 'Desconto excede o limite máximo de 25% do subtotal.',
        coupon: null,
        discountAmount: 0,
        finalTotal: 100,
      },
    });

    await expect(marketingService.validateCoupon('TOOBIG', 'user1', 100, [], 'card'))
      .rejects.toThrow('O desconto deste cupom ultrapassa o limite permitido para o subtotal do seu carrinho.');

    expect(mockPost).toHaveBeenCalledWith('/catalog/coupons/validations', {
      code: 'TOOBIG',
      total: 100,
      items: [],
      paymentMethod: 'card',
    }, expect.any(Object));
  });

  it('should send customerEmail for guest coupon validation (per-e-mail usage limit)', async () => {
    mockPost.mockResolvedValue({
      data: {
        valid: true,
        message: 'Cupom válido.',
        coupon: {
          id: 'c3',
          code: 'PUBLIC10',
          discountType: 'PERCENTAGE',
          discountValue: 10,
          active: true,
        },
        discountAmount: 10,
        finalTotal: 90,
      },
    });

    await marketingService.validateCoupon('PUBLIC10', undefined, 100, [], 'pix', 'visitante@test.com');

    // Guest: no JWT, so the checkout e-mail is the identity sent to the backend.
    expect(mockPost).toHaveBeenCalledWith('/catalog/coupons/validations', {
      code: 'PUBLIC10',
      total: 100,
      items: [],
      paymentMethod: 'pix',
      customerEmail: 'visitante@test.com',
    }, expect.any(Object));
  });

  it('should omit customerEmail for logged users to keep the payload unchanged', async () => {
    mockPost.mockResolvedValue({
      data: {
        valid: true,
        message: 'Cupom válido.',
        coupon: {
          id: 'c4',
          code: 'PROMO10',
          discountType: 'PERCENTAGE',
          discountValue: 10,
          active: true,
        },
        discountAmount: 10,
        finalTotal: 90,
      },
    });

    await marketingService.validateCoupon('PROMO10', 'user1', 100, [], 'pix');

    expect(mockPost).toHaveBeenCalledWith('/catalog/coupons/validations', {
      code: 'PROMO10',
      total: 100,
      items: [],
      paymentMethod: 'pix',
    }, expect.any(Object));
  });
});

describe('marketingService.getAvailableCoupons', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('should normalize each coupon in the page content', async () => {
    const mockGet = api.get as jest.Mock;
    mockGet.mockResolvedValue({
      data: {
        content: [
          {
            id: 'c1',
            code: 'PROMO10',
            discountType: 'PERCENTAGE',
            discountValue: 10,
            active: true,
          },
          {
            id: 'c2',
            code: 'FLAT5',
            discountType: 'FIXED',
            discountValue: 5,
            active: true,
          },
        ],
        totalElements: 2,
      },
    });

    const results = await marketingService.getAvailableCoupons();

    expect(results).toHaveLength(2);
    expect(results[0].value).toBe(10);
    expect(results[0].discountType).toBe('PERCENTAGE');
    expect(results[1].value).toBe(5);
    expect(results[1].discountType).toBe('FIXED');
  });
});
