import { creatorService, creatorPublicService } from './creatorService';
import api from './api';

// Mock do api
jest.mock('./api', () => ({
  __esModule: true,
  default: {
    get: jest.fn(),
    post: jest.fn(),
    patch: jest.fn(),
  },
}));

describe('creatorService', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('getProfile', () => {
    it('should fetch creator profile successfully', async () => {
      const mockCreator = {
        id: 'creator-123',
        userId: 'user-123',
        name: 'Test Creator',
        email: 'creator@test.com',
        code: 'CREATOR123',
        commissionRate: 10.0,
        status: 'APPROVED',
        createdAt: '2024-01-01T00:00:00Z',
        updatedAt: '2024-01-01T00:00:00Z',
      };
      (api.get as jest.Mock).mockResolvedValueOnce({ data: mockCreator });

      const result = await creatorService.getProfile();

      expect(api.get).toHaveBeenCalledWith('/creator/profile', { headers: expect.any(Object) });
      expect(result).toEqual(mockCreator);
    });

    it('should handle error when fetching profile', async () => {
      (api.get as jest.Mock).mockRejectedValueOnce(new Error('API Error'));

      await expect(creatorService.getProfile()).rejects.toThrow('API Error');
    });
  });

  describe('getMetrics', () => {
    it('should fetch creator metrics successfully', async () => {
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

      expect(api.get).toHaveBeenCalledWith('/creator/metrics', { headers: expect.any(Object) });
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
          creatorId: 'creator-123',
          orderId: 'order-1',
          value: 10.5,
          status: 'PENDING',
          createdAt: '2024-01-01T00:00:00Z',
          availableAt: '2024-01-08T00:00:00Z',
        },
      ];
      (api.get as jest.Mock).mockResolvedValueOnce({ data: mockCommissions });

      const result = await creatorService.getCommissions();

      expect(api.get).toHaveBeenCalledWith('/creator/commissions', { headers: expect.any(Object) });
      expect(result).toEqual(mockCommissions);
    });
  });

  describe('getCoupon', () => {
    it('should fetch creator coupon successfully', async () => {
      const mockCoupon = {
        id: 'coupon-123',
        creatorId: 'creator-123',
        code: 'CREATOR123',
        discountPercentage: 5,
        active: true,
        usageCount: 10,
        usageLimit: 100,
      };
      (api.get as jest.Mock).mockResolvedValueOnce({ data: mockCoupon });

      const result = await creatorService.getCoupon();

      expect(api.get).toHaveBeenCalledWith('/creator/coupon', { headers: expect.any(Object) });
      expect(result).toEqual(mockCoupon);
    });
  });

  describe('sendSupportMessage', () => {
    it('should send support message successfully', async () => {
      const mockRequest = {
        creatorId: 'creator-123',
        message: 'Help with commission',
      };
      (api.post as jest.Mock).mockResolvedValueOnce({ data: null });

      await creatorService.sendSupportMessage(mockRequest);

      expect(api.post).toHaveBeenCalledWith('/creator/support/message', mockRequest, {
        headers: expect.any(Object),
      });
    });
  });
});

describe('creatorPublicService', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('applyForCreator', () => {
    it('should apply to become a creator successfully', async () => {
      const mockRequest = {
        userId: 'user-123',
        name: 'Test Creator',
        email: 'creator@test.com',
      };
      const mockCreator = { ...mockRequest, id: 'creator-123', status: 'PENDING' };
      (api.post as jest.Mock).mockResolvedValueOnce({ data: mockCreator });

      const result = await creatorPublicService.applyForCreator(mockRequest);

      expect(api.post).toHaveBeenCalledWith('/creator/apply', mockRequest, {
        headers: expect.any(Object),
      });
      expect(result).toEqual(mockCreator);
    });
  });

  describe('validateCoupon', () => {
    it('should validate coupon successfully', async () => {
      const mockResponse = { valid: true, creator: { id: 'creator-123', code: 'CREATOR123' } };
      (api.get as jest.Mock).mockResolvedValueOnce({ data: mockResponse });

      const result = await creatorPublicService.validateCoupon('CREATOR123');

      expect(api.get).toHaveBeenCalledWith('/creator/CREATOR123/validate', {
        headers: expect.any(Object),
      });
      expect(result).toEqual(mockResponse);
    });

    it('should return invalid response on error', async () => {
      (api.get as jest.Mock).mockRejectedValueOnce(new Error('Invalid coupon'));

      const result = await creatorPublicService.validateCoupon('INVALID');

      expect(result).toEqual({ valid: false, creator: null });
    });
  });
});
