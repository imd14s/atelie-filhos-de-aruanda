import { describe, it, expect, beforeEach } from '@jest/globals';
import '@testing-library/jest-dom';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MyCoupons } from './MyCoupons';
import { AffiliateCoupon } from '@/types'

// Mock do formatPercentage
jest.mock('../../utils/creatorFormatters', () => ({
  formatPercentage: (value: number) => `${value}%`,
}));

// Mock do navigator.clipboard
const mockWriteToClipboard = jest.fn();
Object.assign(navigator, {
  clipboard: {
    writeText: mockWriteToClipboard,
  },
});

const mockCoupon: AffiliateCoupon = {
  id: 'coupon-123',
  affiliateId: 'affiliate-123',
  code: 'AFFILIATE123',
  discountPercentage: 5,
  active: true,
  usageCount: 10,
  usageLimit: 100,
};

describe('MyCoupons', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  describe('Loading State', () => {
    it('should display loading skeleton when loading is true', () => {
      render(<MyCoupons coupon={null} loading={true} error={null} onShare={jest.fn()} />);

      const skeleton = document.querySelector('.animate-pulse');
      expect(skeleton).toBeTruthy();
    });
  });

  describe('Error State', () => {
    it('should display error message when error is present', () => {
      render(
        <MyCoupons 
          coupon={null} 
          loading={false} 
          error="Erro ao carregar cupom" 
          onShare={jest.fn()} 
        />
      );

      expect(screen.getByText(/erro ao carregar cupom/i)).toBeDefined();
    });
  });

  describe('Empty State', () => {
    it('should display empty state when no coupon available', () => {
      render(
        <MyCoupons 
          coupon={null} 
          loading={false} 
          error={null} 
          onShare={jest.fn()} 
        />
      );

      expect(screen.getByText(/nenhum cupom disponível/i)).toBeDefined();
    });
  });

  describe('Success State', () => {
    it('should display coupon code and details', () => {
      render(
        <MyCoupons 
          coupon={mockCoupon} 
          loading={false} 
          error={null} 
          onShare={jest.fn()} 
        />
      );

      expect(screen.getByText('AFFILIATE123')).toBeDefined();
      expect(screen.getByText(/desconto/i)).toBeDefined();
      expect(screen.getByText(/5%/i)).toBeDefined();
      expect(screen.getByText(/ativo/i)).toBeDefined();
    });

    it('should display usage progress', () => {
      render(
        <MyCoupons 
          coupon={mockCoupon} 
          loading={false} 
          error={null} 
          onShare={jest.fn()} 
        />
      );

      expect(screen.getByText(/10 \/ 100/i)).toBeDefined();
      expect(screen.getByText(/progresso de uso/i)).toBeDefined();
    });
  });

  describe('Copy Functionality', () => {
    it('should copy coupon code to clipboard when copy button clicked', async () => {
      mockWriteToClipboard.mockResolvedValue(undefined);

      render(
        <MyCoupons 
          coupon={mockCoupon} 
          loading={false} 
          error={null} 
          onShare={jest.fn()} 
        />
      );

    const copyButton = document.querySelector('button[aria-label="Copiar código"]');
    expect(copyButton).toBeTruthy();
    if (copyButton) fireEvent.click(copyButton);

      await waitFor(() => {
        expect(mockWriteToClipboard).toHaveBeenCalledWith('AFFILIATE123');
      });

    // Verifica se o ícone de check aparece após copiar
    const checkIcon = document.querySelector('[data-testid="copy-success-icon"]') || document.querySelector('svg.text-green-500');
    expect(checkIcon).toBeTruthy();
    });
  });

  describe('Share Functionality', () => {
    it('should call onShare when share button clicked', () => {
      const handleShare = jest.fn();

      render(
        <MyCoupons 
          coupon={mockCoupon} 
          loading={false} 
          error={null} 
          onShare={handleShare} 
        />
      );

      const shareButton = screen.getByText(/compartilhar cupom/i).closest('button');
      if (shareButton) {
        fireEvent.click(shareButton);
      }

      expect(handleShare).toHaveBeenCalled();
    });
  });

  describe('Inactive Coupon', () => {
    it('should display inactive status when coupon is not active', () => {
      const inactiveCoupon = { ...mockCoupon, active: false };

      render(
        <MyCoupons
          coupon={inactiveCoupon}
          loading={false}
          error={null}
          onShare={jest.fn()}
        />
      );

      const inactiveElements = screen.getAllByText(/inativo/i);
      expect(inactiveElements.length).toBeGreaterThanOrEqual(1);
    });
  });

  describe('Accessibility', () => {
    it('should have proper ARIA labels', () => {
      render(
        <MyCoupons 
          coupon={mockCoupon} 
          loading={false} 
          error={null} 
          onShare={jest.fn()} 
        />
      );

    const copyButton = document.querySelector('button[aria-label="Copiar código"]');
    expect(copyButton).toBeTruthy();
    const shareButton = screen.getByText(/compartilhar cupom/i).closest('button');
    expect(shareButton).toBeTruthy();
    });
  });
});
