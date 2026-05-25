import { renderHook, waitFor, act } from '@testing-library/react';
import React from 'react';
import { useMercadoPago } from './useMercadoPago';
import { PaymentProvider } from '../context/PaymentContext';
import api from '../services/api';

jest.mock('../services/api', () => ({
  __esModule: true,
  default: { get: jest.fn() },
}));
jest.mock('../services/productService', () => ({
  TENANT_HEADER: { 'X-Tenant-ID': 'default' },
}));

const MP_SDK_SRC = 'https://sdk.mercadopago.com/js/v2';
const SECURITY_SCRIPT_SRC = 'https://www.mercadopago.com/v2/security.js';

const mockPaymentConfig = {
  publicKey: 'TEST-mp-key-123',
  cardActive: true,
  maxInstallments: 10,
  interestFree: 3,
  pixActive: true,
  pixDiscountPercent: 5,
  boletoActive: false,
};

const noKeyConfig = {
  publicKey: null,
  cardActive: false,
  pixActive: false,
};

const mockMpConstructor = jest.fn().mockImplementation(() => ({
  cardForm: jest.fn(),
  getInstallments: jest.fn().mockResolvedValue([]),
}));

const cleanupDom = () => {
  document.querySelectorAll('script[src*="mercadopago"]').forEach(script => script.remove());
  delete (window as Record<string, unknown>).MercadoPago;
  delete (window as Record<string, unknown>).MP_DEVICE_SESSION_ID;
  localStorage.clear();
};

describe('useMercadoPago - idempotent script injection', () => {
  beforeEach(() => {
    cleanupDom();
    jest.restoreAllMocks();
    mockMpConstructor.mockClear();
  });

  it('T01: First mount instantiates MP instance when SDK already on window', async () => {
    (window as Record<string, unknown>).MercadoPago = mockMpConstructor;
    (window as Record<string, unknown>).MP_DEVICE_SESSION_ID = 'device-session-123';
    (api.get as jest.Mock).mockResolvedValue({ data: mockPaymentConfig });

    const { result } = renderHook(() => useMercadoPago(), {
      wrapper: ({ children }) => <PaymentProvider>{children}</PaymentProvider>,
    });

    await waitFor(() => expect(result.current.mpInstance).not.toBeNull(), { timeout: 8000 });

    expect(mockMpConstructor).toHaveBeenCalledWith('TEST-mp-key-123', { locale: 'pt-BR' });
    expect(result.current.isConfigured).toBe(true);
  });

  it('T02: Remount does not duplicate scripts — idempotent', async () => {
    (window as Record<string, unknown>).MercadoPago = mockMpConstructor;
    (window as Record<string, unknown>).MP_DEVICE_SESSION_ID = 'device-session-123';

    const existingSdk = document.createElement('script');
    existingSdk.src = MP_SDK_SRC;
    existingSdk.setAttribute('data-mp-loaded', 'true');
    document.body.appendChild(existingSdk);

    const existingSec = document.createElement('script');
    existingSec.src = SECURITY_SCRIPT_SRC;
    existingSec.setAttribute('data-mp-security-loaded', 'true');
    document.body.appendChild(existingSec);

    (api.get as jest.Mock).mockResolvedValue({ data: mockPaymentConfig });

    const { result } = renderHook(() => useMercadoPago(), {
      wrapper: ({ children }) => <PaymentProvider>{children}</PaymentProvider>,
    });

    await waitFor(() => expect(result.current.mpInstance).not.toBeNull(), { timeout: 8000 });

    const mpLoadedCount = document.querySelectorAll('[data-mp-loaded]').length;
    const secLoadedCount = document.querySelectorAll('[data-mp-security-loaded]').length;
    expect(mpLoadedCount).toBe(1);
    expect(secLoadedCount).toBe(1);
  });

  it('T03: Without publicKey — does not try to load', async () => {
    (api.get as jest.Mock).mockResolvedValue({ data: noKeyConfig });

    const { result } = renderHook(() => useMercadoPago(), {
      wrapper: ({ children }) => <PaymentProvider>{children}</PaymentProvider>,
    });

    await waitFor(() => expect(result.current.loading).toBe(false), { timeout: 8000 });

    expect(result.current.mpInstance).toBeNull();
    expect(result.current.isConfigured).toBe(false);
    expect(document.querySelectorAll('script[src*="mercadopago"]').length).toBe(0);
  });

  it('BV01: SDK takes longer than timeout — clear error, not hanging', async () => {
    const consoleSpy = jest.spyOn(console, 'error').mockImplementation(() => {});

    jest.useFakeTimers();
    let currentTime = 1000000;
    jest.spyOn(Date, 'now').mockImplementation(() => currentTime);

    (api.get as jest.Mock).mockResolvedValue({ data: mockPaymentConfig });

    const { result } = renderHook(() => useMercadoPago(), {
      wrapper: ({ children }) => <PaymentProvider>{children}</PaymentProvider>,
    });

    await act(async () => {
      jest.advanceTimersByTime(1000);
      currentTime += 1000;
    });

    const sdkScript = document.querySelector('script[src*="sdk.mercadopago"]') as HTMLScriptElement | null;
    const sdkOnload = sdkScript?.onload?.bind(sdkScript);
    if (sdkOnload) {
      act(() => {
        sdkOnload(new Event('load'));
      });
    }

    const secScript = document.querySelector('script[src*="security.js"]') as HTMLScriptElement | null;
    const secOnload = secScript?.onload?.bind(secScript);
    if (secOnload) {
      act(() => {
        secOnload(new Event('load'));
      });
    }

    for (let step = 0; step < 20; step++) {
      await act(async () => {
        jest.advanceTimersByTime(1000);
        currentTime += 1000;
      });
      if (result.current.error) break;
    }

    expect(result.current.mpInstance).toBeNull();
    expect(result.current.error).toBe('Tempo esgotado ao carregar SDK do Mercado Pago.');
    expect(result.current.loading).toBe(false);

    consoleSpy.mockRestore();
    (Date.now as jest.Mock).mockRestore();
    jest.useRealTimers();
  }, 20000);

  it('SEC01: Script URL is hardcoded — not controlled by user input', async () => {
    (window as Record<string, unknown>).MercadoPago = mockMpConstructor;
    (window as Record<string, unknown>).MP_DEVICE_SESSION_ID = 'device-session-123';
    (api.get as jest.Mock).mockResolvedValue({ data: mockPaymentConfig });

    const { result } = renderHook(() => useMercadoPago(), {
      wrapper: ({ children }) => <PaymentProvider>{children}</PaymentProvider>,
    });

    await waitFor(() => expect(result.current.loading).toBe(false), { timeout: 8000 });

    expect(result.current.mpInstance).not.toBeNull();

    const allScripts = document.querySelectorAll('script[src]');
    const srcs = Array.from(allScripts).map(scriptEl => scriptEl.getAttribute('src'));
    const mpSrcs = srcs.filter(scriptSrc => scriptSrc && scriptSrc.includes('mercadopago'));
    for (const src of mpSrcs) {
      expect(src).toMatch(/^https:\/\/(sdk\.mercadopago\.com|www\.mercadopago\.com)/);
    }
  });
});
