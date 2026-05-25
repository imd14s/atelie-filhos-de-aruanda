import { PaymentProvider, usePayment } from './PaymentContext';
import { renderHook, waitFor } from '@testing-library/react';
import React from 'react';
import api from '../services/api';

jest.mock('../services/api', () => ({
  __esModule: true,
  default: { get: jest.fn() },
}));
jest.mock('../services/productService', () => ({
  TENANT_HEADER: { 'X-Tenant-ID': 'default' },
}));

interface PaymentSettingsScenario {
  scenarioId: string;
  description: string;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  input: { apiResponse: Record<string, unknown> };
  expectedMaxInstallments: number;
  expectedInterestFree: number;
}

const paymentSettingsMatrix: readonly PaymentSettingsScenario[] = [
  {
    scenarioId: 'CF01',
    description: 'Backend returns full config with maxInstallments=10 and interestFree=3',
    securityLevel: 'LOW',
    input: {
      apiResponse: {
        publicKey: 'TEST-key',
        cardActive: true,
        maxInstallments: 10,
        interestFree: 3,
        pixActive: true,
        pixDiscountPercent: 5,
      },
    },
    expectedMaxInstallments: 10,
    expectedInterestFree: 3,
  },
  {
    scenarioId: 'CF02',
    description: 'Backend returns config without maxInstallments - should default to null (not 12)',
    securityLevel: 'MEDIUM',
    input: {
      apiResponse: {
        publicKey: 'TEST-key',
        cardActive: true,
        pixActive: true,
        pixDiscountPercent: 0,
      },
    },
    expectedMaxInstallments: null as unknown as number,
    expectedInterestFree: null as unknown as number,
  },
  {
    scenarioId: 'CF03',
    description: 'Backend returns config with maxInstallments=0 - should keep 0',
    securityLevel: 'LOW',
    input: {
      apiResponse: {
        publicKey: 'TEST-key',
        cardActive: true,
        maxInstallments: 0,
        interestFree: 0,
        pixActive: true,
        pixDiscountPercent: 0,
      },
    },
    expectedMaxInstallments: 0,
    expectedInterestFree: 0,
  },
  {
    scenarioId: 'BC01',
    description: 'Backend returns maxInstallments=1 and interestFree=1',
    securityLevel: 'LOW',
    input: {
      apiResponse: {
        publicKey: 'TEST-key',
        cardActive: true,
        maxInstallments: 1,
        interestFree: 1,
        pixActive: true,
        pixDiscountPercent: 0,
      },
    },
    expectedMaxInstallments: 1,
    expectedInterestFree: 1,
  },
];

describe('PaymentContext - no hardcoded installment defaults', () => {
  beforeEach(() => {
    localStorage.clear();
  });
  afterEach(() => {
    jest.restoreAllMocks();
  });

  for (const scenario of paymentSettingsMatrix) {
    it(`${scenario.scenarioId}: ${scenario.description}`, async () => {
      (api.get as jest.Mock).mockResolvedValue({ data: scenario.input.apiResponse });

      const { result } = renderHook(() => usePayment(), {
        wrapper: ({ children }) => <PaymentProvider>{children}</PaymentProvider>,
      });

      await waitFor(() => expect(result.current.loading).toBe(false), { timeout: 5000 });

      expect(result.current.settings?.mercadoPago.methods.card.maxInstallments).toBe(scenario.expectedMaxInstallments);
      expect(result.current.settings?.mercadoPago.methods.card.interestFree).toBe(scenario.expectedInterestFree);
    });
  }
});
