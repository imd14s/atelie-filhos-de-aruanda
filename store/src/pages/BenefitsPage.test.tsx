import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import '@testing-library/jest-dom';

import BenefitsPage from './BenefitsPage';
import marketingService from '../services/marketingService';
import { Coupon } from '../types';

jest.mock('../services/marketingService');

// SEO uses react-helmet-async which requires a HelmetProvider — stub it away.
jest.mock('../components/SEO', () => () => null);

// react-router-dom is imported by the SUT via Link/useOutletContext — we mock both
// so the component can be rendered standalone.
jest.mock('react-router-dom', () => ({
  ...jest.requireActual('react-router-dom'),
  Link: ({ children, to }: { children: React.ReactNode; to: string }) => <a href={to}>{children}</a>,
  useOutletContext: () => ({ user: { id: 'user-1', email: 'user@test.com' } }),
}));

const mockedService = marketingService as jest.Mocked<typeof marketingService>;

/**
 * BenefitsPage renders only the coupons that the backend declares redeemable for
 * the authenticated user. The test enforces that:
 *   - what the API returns is what shows up (no client-side filter masking bugs)
 *   - already redeemed/expired/exhausted coupons are NOT rendered (because the
 *     /catalog/coupons/me endpoint omits them — see CouponService.getMyCoupons)
 */
describe('BenefitsPage', () => {
  const buildCoupon = (overrides: Partial<Coupon> = {}): Coupon => ({
    id: 'c1',
    code: 'WELCOME10',
    discountType: 'PERCENTAGE',
    type: 'PERCENTAGE',
    value: 10,
    active: true,
    ...overrides,
  });

  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('renders each coupon returned by the API', async () => {
    mockedService.getAvailableCoupons.mockResolvedValue([
      buildCoupon({ id: 'a', code: 'WELCOME10' }),
      buildCoupon({ id: 'b', code: 'FALLBACK5', value: 5, type: 'FIXED_AMOUNT', discountType: 'FIXED_AMOUNT' }),
    ]);

    render(<BenefitsPage />);

    await waitFor(() => {
      expect(screen.getByText('WELCOME10')).toBeInTheDocument();
      expect(screen.getByText('FALLBACK5')).toBeInTheDocument();
    });
  });

  it('shows the empty state when the API returns no coupons', async () => {
    // Simulates the scenario where every coupon previously available to the user
    // has been redeemed (filtered out by the backend) — the page must collapse
    // into the "nenhum cupom disponível" message.
    mockedService.getAvailableCoupons.mockResolvedValue([]);

    render(<BenefitsPage />);

    await waitFor(() => {
      expect(screen.getByText('Nenhum cupom disponível')).toBeInTheDocument();
    });
  });

  it('does not render any coupon code when the API hides the consumed coupon', async () => {
    // End-to-end intent: after the user redeems WELCOME10 the backend
    // filters it out from /catalog/coupons/me, so the page must not show
    // its code anywhere.
    mockedService.getAvailableCoupons.mockResolvedValue([]);

    render(<BenefitsPage />);

    await waitFor(() => {
      expect(screen.queryByText('WELCOME10')).not.toBeInTheDocument();
    });
  });

  it('gracefully falls back to empty state if the API errors out', async () => {
    mockedService.getAvailableCoupons.mockRejectedValue(new Error('network'));

    render(<BenefitsPage />);

    await waitFor(() => {
      expect(screen.getByText('Nenhum cupom disponível')).toBeInTheDocument();
    });
  });
});
