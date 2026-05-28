import { renderHook, waitFor, act } from '@testing-library/react';
import React from 'react';
import { useMercadoPago } from './useMercadoPago';
import { initMercadoPago } from '@mercadopago/sdk-react';
import { PaymentProvider } from '../context/PaymentContext';
import api from '../services/api';

jest.mock('../services/api', () => ({
  __esModule: true,
  default: { get: jest.fn() },
}));
jest.mock('../services/productService', () => ({
  TENANT_HEADER: { 'X-Tenant-ID': 'default' },
}));
jest.mock('@mercadopago/sdk-react', () => ({
  initMercadoPago: jest.fn(),
}));

const mockPaymentConfig = {
  publicKey: 'TEST-mp-key-123',
  cardActive: true,
  maxInstallments: 10,
  interestFree: 3,
  pixActive: true,
  pixDiscountPercent: 5,
  boletoActive: false,
};

const noKeyConfig = { publicKey: null, cardActive: false, pixActive: false };

const wrapper = ({ children }: { children: React.ReactNode }) => (
  <PaymentProvider>{children}</PaymentProvider>
);

beforeEach(() => {
  jest.clearAllMocks();
  localStorage.clear();
});

describe('useMercadoPago', () => {
  describe('contrato com @mercadopago/sdk-react', () => {
    it('chama initMercadoPago com a publicKey quando o PaymentContext carrega', async () => {
      (api.get as jest.Mock).mockResolvedValue({ data: mockPaymentConfig });

      const { result } = renderHook(() => useMercadoPago(), { wrapper });

      await waitFor(() => expect(result.current.isConfigured).toBe(true));
      expect(initMercadoPago).toHaveBeenCalledWith('TEST-mp-key-123', { locale: 'pt-BR' });
    });

    it('não chama initMercadoPago quando publicKey está ausente', async () => {
      (api.get as jest.Mock).mockResolvedValue({ data: noKeyConfig });

      const { result } = renderHook(() => useMercadoPago(), { wrapper });

      await waitFor(() => expect(result.current.loading).toBe(false));
      expect(result.current.isConfigured).toBe(false);
      expect(initMercadoPago).not.toHaveBeenCalled();
    });

    it('expõe config.card e config.pix vindos do PaymentContext', async () => {
      (api.get as jest.Mock).mockResolvedValue({ data: mockPaymentConfig });

      const { result } = renderHook(() => useMercadoPago(), { wrapper });

      await waitFor(() => expect(result.current.isConfigured).toBe(true));
      expect(result.current.config?.card.active).toBe(true);
      expect(result.current.config?.card.maxInstallments).toBe(10);
      expect(result.current.config?.pix.active).toBe(true);
      expect(result.current.config?.pix.discountPercent).toBe(5);
    });
  });

  describe('propagação de erro', () => {
    it('propaga error do PaymentContext quando a API de config falha', async () => {
      (api.get as jest.Mock).mockRejectedValue({ response: { status: 500 } });

      const { result } = renderHook(() => useMercadoPago(), { wrapper });

      await waitFor(() => expect(result.current.loading).toBe(false));
      expect(result.current.error).toBeTruthy();
      expect(result.current.isConfigured).toBe(false);
    });

    it('captura erro de initMercadoPago sem quebrar o hook', async () => {
      (api.get as jest.Mock).mockResolvedValue({ data: { ...mockPaymentConfig, publicKey: 'TEST-key-err' } });
      (initMercadoPago as jest.Mock).mockImplementationOnce(() => {
        throw new Error('SDK init failed');
      });

      const { result } = renderHook(() => useMercadoPago(), { wrapper });

      await waitFor(() => expect(result.current.error).toContain('SDK init failed'));
      expect(result.current.isConfigured).toBe(true);
    });
  });

  describe('idempotência', () => {
    it('não chama initMercadoPago de novo se a publicKey já foi inicializada', async () => {
      (api.get as jest.Mock).mockResolvedValue({ data: { ...mockPaymentConfig, publicKey: 'TEST-key-idem' } });

      const { rerender } = renderHook(() => useMercadoPago(), { wrapper });
      await waitFor(() => expect(initMercadoPago).toHaveBeenCalledWith('TEST-key-idem', { locale: 'pt-BR' }));
      const callsAfterFirst = (initMercadoPago as jest.Mock).mock.calls.length;

      // Forçar re-render — module-level flag deve impedir nova chamada com a MESMA key.
      act(() => { rerender(); });
      await new Promise(resolve => setTimeout(resolve, 10));
      expect((initMercadoPago as jest.Mock).mock.calls.length).toBe(callsAfterFirst);
    });
  });
});
