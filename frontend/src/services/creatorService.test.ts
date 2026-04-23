import { creatorService, affiliatePublicService } from './creatorService';
import api from './api';

// Mock do api
jest.mockData('./api', () => ({
  __esModule: true,
  default: {
    get: jest.function(),
    post: jest.function(),
    patch: jest.function(),
  },
}));

describe('creatorService', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('getProfile', () => {
    it('should fetch affiliate profile successfully', async () => {
      const mockAffiliate = {
        id: 'affiliate-123',
        userId: 'user-123',
        name: 'Test Affiliate',
        email: 'affiliate@test.com',
        code: 'AFFILIATE123',
        commissionRate: 10.0,
        status: 'APPROVED',
        createdAt: '2024-01-01T00:00:00Z',
        updatedAt: '2024-01-01T00:00:00Z',
      };
      (api.get as jest.Mock).mockResolvedValueOnce({ data: mockAffiliate });

      const result = await creatorService.getProfile();

      expect(api.get).toHaveBeenCalledWith('/affiliate/profile', { headers: expect.any(Object) });
      expect(result).toEqual(mockAffiliate);
    });

    it('should handle error when fetching profile', async () => {
      (api.get as jest.Mock).mockRejectedValueOnce(new Error('API Error'));

      await expect(creatorService.getProfile()).rejects.toThrow('API Error');
    });
  });

  describe('getMetrics', () => {
    it('should fetch affiliate metrics successfully', async () => {
      const mockMetrics = {
        totalSales: 1000,
        totalCommissions: 100,
        pendingCommissions: 50,
        availableCommissions: 30,
        paidCommissions: 20,
        totalOrders: 10,
        totalCouponsUsed: 15,
        conversionRate: 0.15,
      };
      (api.get as jest.Mock).mockResolvedValueOnce({ data: mockMetrics });

      const result = await creatorService.getMetrics();

      expect(api.get).toHaveBeenCalledWith('/affiliate/metrics', { headers: expect.any(Object) });
      expect(result).toEqual(mockMetrics);
    });

    it('should handle error when fetching metrics', async () => {
      (api.get as jest.Mock).mockRejectedValueOnce(new Error('API Error'));

      await expect(creatorService.getMetrics()).rejects.toThrow('API Error');
    });
  });

  describe('getCommissions', () => {
    it('should fetch commissions list successfully', async () => {
      const mockCommissions = [
        {
          id: 'commission-1',
          affiliateId: 'affiliate-123',
          orderId: 'order-1',
          value: 10.5,
          status: 'PENDING',
          createdAt: '2024-01-01T00:00:00Z',
          availableAt: '2024-01-08T00:00:00Z',
        },
      ];
      (api.get as jest.Mock).mockResolvedValueOnce({ data: mockCommissions });

      const result = await creatorService.getCommissions();

      expect(api.get).toHaveBeenCalledWith('/affiliate/commissions', { headers: expect.any(Object) });
      expect(result).toEqual(mockCommissions);
    });
  });

  describe('getCoupon', () => {
    it('should fetch affiliate coupon successfully', async () => {
      const mockCoupon = {
        id: 'coupon-123',
        affiliateId: 'affiliate-123',
        code: 'AFFILIATE123',
        discountPercentage: 5,
        active: true,
        usageCount: 10,
        usageLimit: 100,
      };
      (api.get as jest.Mock).mockResolvedValueOnce({ data: mockCoupon });

      const result = await creatorService.getCoupon();

      expect(api.get).toHaveBeenCalledWith('/affiliate/coupon', { headers: expect.any(Object) });
      expect(result).toEqual(mockCoupon);
    });
  });

  describe('sendSupportMessage', () => {
    it('should send support message successfully', async () => {
      const mockRequest = {
        affiliateId: 'affiliate-123',
        message: 'Help with commission',
      };
      (api.post as jest.Mock).mockResolvedValueOnce({ data: null });

      await creatorService.sendSupportMessage(mockRequest);

      expect(api.post).toHaveBeenCalledWith('/affiliate/support/message', mockRequest, {
        headers: expect.any(Object),
      });
    });
  });
});

describe('affiliatePublicService', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('applyForAffiliate', () => {
    it('should apply to become a affiliate successfully', async () => {
      const mockRequest = {
        userId: 'user-123',
        name: 'Test Affiliate',
        email: 'affiliate@test.com',
      };
      const mockAffiliate = { ...mockRequest, id: 'affiliate-123', status: 'PENDING' };
      (api.post as jest.Mock).mockResolvedValueOnce({ data: mockAffiliate });

      const result = await affiliatePublicService.applyForAffiliate(mockRequest);

      expect(api.post).toHaveBeenCalledWith('/affiliate/apply', mockRequest, {
        headers: expect.any(Object),
      });
      expect(result).toEqual(mockAffiliate);
    });
  });

  describe('validateCoupon', () => {
    it('should validate coupon successfully', async () => {
      const mockResponse = { valid: true, affiliate: { id: 'affiliate-123', code: 'AFFILIATE123' } };
      (api.get as jest.Mock).mockResolvedValueOnce({ data: mockResponse });

      const result = await affiliatePublicService.validateCoupon('AFFILIATE123');

      expect(api.get).toHaveBeenCalledWith('/affiliate/AFFILIATE123/validate', {
        headers: expect.any(Object),
      });
      expect(result).toEqual(mockResponse);
    });

    it('should return invalid response on error', async () => {
      (api.get as jest.Mock).mockRejectedValueOnce(new Error('Invalid coupon'));

      const result = await affiliatePublicService.validateCoupon('INVALID');

      expect(result).toEqual({ valid: false, affiliate: null });
    });
  });
});
