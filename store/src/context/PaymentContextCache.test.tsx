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

interface CacheScenario {
  scenarioId: string;
  description: string;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  setup: () => void;
  input: { apiResponse?: Record<string, unknown> };
  expectedHttpGetCalls: number;
  expectedSettings: 'populated' | 'null';
  expectedError: string | null;
  extraAssert?: (result: { current: ReturnType<typeof usePayment> }) => void;
}

const CACHE_KEY = 'mp_payment_settings';
const CACHE_TTL_MS = 5 * 60 * 1000;

const validApiResponse = {
  publicKey: 'TEST-key-cached',
  cardActive: true,
  maxInstallments: 10,
  interestFree: 3,
  pixActive: true,
  pixDiscountPercent: 5,
  boletoActive: false,
};

const cacheScenarioMatrix: readonly CacheScenario[] = [
  {
    scenarioId: 'T01',
    description: 'First fetch populates cache — API called once',
    securityLevel: 'LOW',
    setup: () => { localStorage.clear(); },
    input: { apiResponse: validApiResponse },
    expectedHttpGetCalls: 1,
    expectedSettings: 'populated',
    expectedError: null,
  },
  {
    scenarioId: 'T02',
    description: 'Second mount uses cache — no API call',
    securityLevel: 'LOW',
    setup: () => {
      localStorage.clear();
      const cacheEntry = {
        timestamp: Date.now(),
        data: validApiResponse,
      };
      localStorage.setItem(CACHE_KEY, JSON.stringify(cacheEntry));
    },
    input: {},
    expectedHttpGetCalls: 0,
    expectedSettings: 'populated',
    expectedError: null,
  },
  {
    scenarioId: 'BV01',
    description: 'Cache expired (TTL > 5min) — refetch happens',
    securityLevel: 'MEDIUM',
    setup: () => {
      localStorage.clear();
      const cacheEntry = {
        timestamp: Date.now() - CACHE_TTL_MS - 1000,
        data: validApiResponse,
      };
      localStorage.setItem(CACHE_KEY, JSON.stringify(cacheEntry));
    },
    input: { apiResponse: validApiResponse },
    expectedHttpGetCalls: 1,
    expectedSettings: 'populated',
    expectedError: null,
  },
  {
    scenarioId: 'BV02',
    description: 'Cache corrupted (invalid JSON) — fallback HTTP, cache cleaned',
    securityLevel: 'MEDIUM',
    setup: () => {
      localStorage.clear();
      localStorage.setItem(CACHE_KEY, '{not-json');
    },
    input: { apiResponse: validApiResponse },
    expectedHttpGetCalls: 1,
    expectedSettings: 'populated',
    expectedError: null,
    extraAssert: () => {
      const stored = localStorage.getItem(CACHE_KEY);
      expect(stored).not.toBe('{not-json');
    },
  },
  {
    scenarioId: 'SEC01',
    description: 'Cache does not contain PII — no CPF/email/token in stored data',
    securityLevel: 'HIGH',
    setup: () => {
      localStorage.clear();
    },
    input: {
      apiResponse: {
        ...validApiResponse,
        someUserCpf: '12345678900',
        someEmail: 'user@example.com',
        accessToken: 'APP_USR-secret-token',
      },
    },
    expectedHttpGetCalls: 1,
    expectedSettings: 'populated',
    expectedError: null,
    extraAssert: () => {
      const stored = localStorage.getItem(CACHE_KEY);
      expect(stored).not.toContain('12345678900');
      expect(stored).not.toContain('user@example.com');
      expect(stored).not.toContain('APP_USR-secret-token');
    },
  },
  {
    scenarioId: 'SEC02',
    description: 'Cache does not persist MP access tokens',
    securityLevel: 'HIGH',
    setup: () => {
      localStorage.clear();
    },
    input: {
      apiResponse: {
        ...validApiResponse,
        accessToken: 'APP_USR-secret-token-123',
      },
    },
    expectedHttpGetCalls: 1,
    expectedSettings: 'populated',
    expectedError: null,
    extraAssert: () => {
      const stored = localStorage.getItem(CACHE_KEY);
      expect(stored).not.toContain('APP_USR');
      expect(stored).not.toContain('secret-token');
    },
  },
];

describe('PaymentContext - localStorage cache with TTL', () => {
  beforeEach(() => {
    localStorage.clear();
    (api.get as jest.Mock).mockClear();
  });

  for (const scenario of cacheScenarioMatrix) {
    it(`${scenario.scenarioId}: ${scenario.description}`, async () => {
      scenario.setup();

      if (scenario.input.apiResponse) {
        (api.get as jest.Mock).mockResolvedValue({ data: scenario.input.apiResponse });
      } else {
        (api.get as jest.Mock).mockResolvedValue({ data: validApiResponse });
      }

      const { result } = renderHook(() => usePayment(), {
        wrapper: ({ children }) => <PaymentProvider>{children}</PaymentProvider>,
      });

      await waitFor(() => expect(result.current.loading).toBe(false), { timeout: 5000 });

      expect(api.get).toHaveBeenCalledTimes(scenario.expectedHttpGetCalls);

      if (scenario.expectedSettings === 'populated') {
        expect(result.current.settings).not.toBeNull();
        expect(result.current.settings?.mercadoPago.publicKey).toBe('TEST-key-cached');
      } else {
        expect(result.current.settings).toBeNull();
      }

      if (scenario.expectedError) {
        expect(result.current.error).toBe(scenario.expectedError);
      } else {
        expect(result.current.error).toBeNull();
      }

      if (scenario.extraAssert) {
        scenario.extraAssert(result);
      }
    });
  }
});
