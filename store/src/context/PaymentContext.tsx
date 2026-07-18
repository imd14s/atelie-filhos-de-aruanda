/* eslint-disable react-refresh/only-export-components */
import React, { createContext, useContext, useState, useEffect, ReactNode } from 'react';
import api from '../services/api';
import { TENANT_HEADER } from '../services/productService';

export interface PaymentMethodConfig {
  active: boolean;
  maxInstallments?: number;
  interestFree?: number;
  discountPercent?: number;
}

export interface MercadoPagoMethods {
  card: {
    active: boolean;
    maxInstallments: number | null;
    interestFree: number | null;
  };
  pix: {
    active: boolean;
    discountPercent: number;
  };
  boleto: {
    active: boolean;
  };
}

export interface PaymentSettings {
  mercadoPago: {
    enabled: boolean;
    publicKey: string | null;
    methods: MercadoPagoMethods;
  };
}

interface PaymentContextType {
  settings: PaymentSettings | null;
  loading: boolean;
  error: string | null;
}

const CACHE_KEY = 'mp_payment_settings';
const CACHE_TTL_MS = 5 * 60 * 1000;

/**
 * Strips sensitive fields (PII, tokens, CPF, emails) from API config before
 * writing to localStorage. Returns a sanitized copy containing only the
 * fields that PaymentContext actually consumes.
 * @param config - Raw API response object
 * @returns Sanitized config safe for localStorage persistence
 */
const sanitizeCacheData = (config: Record<string, unknown>): Record<string, unknown> => ({
  publicKey: config.publicKey,
  cardActive: config.cardActive,
  maxInstallments: config.maxInstallments,
  interestFree: config.interestFree,
  pixActive: config.pixActive,
  pixDiscountPercent: config.pixDiscountPercent,
  boletoActive: config.boletoActive,
});

/**
 * Reads cached payment settings from localStorage. Returns null if cache is
 * missing, corrupted, or expired (TTL > 5 minutes).
 * @returns Parsed config data if cache is valid, null otherwise
 */
const readCache = (): Record<string, unknown> | null => {
  try {
    const itemRaw = localStorage.getItem(CACHE_KEY);
    if (!itemRaw) return null;
    const item = JSON.parse(itemRaw);
    if (!item || typeof item.timestamp !== 'number' || !item.data) {
      localStorage.removeItem(CACHE_KEY);
      return null;
    }
    if (Date.now() - item.timestamp > CACHE_TTL_MS) {
      localStorage.removeItem(CACHE_KEY);
      return null;
    }
    return item.data;
  } catch {
    localStorage.removeItem(CACHE_KEY);
    return null;
  }
};

/**
 * Writes payment config to localStorage with current timestamp.
 * Only stores sanitized data (no PII, tokens, or secrets).
 * @param config - Sanitized API config to cache
 */
const writeCache = (config: Record<string, unknown>): void => {
  try {
    const sanitized = sanitizeCacheData(config);
    localStorage.setItem(CACHE_KEY, JSON.stringify({ timestamp: Date.now(), data: sanitized }));
  } catch {
    // localStorage may be full or disabled — degrade silently
  }
};

/**
 * Maps raw API config to PaymentSettings domain object.
 * @param config - Raw API response data
 * @returns PaymentSettings or null if publicKey is absent
 */
const mapConfigToSettings = (config: Record<string, unknown>): PaymentSettings | null => {
  if (!config?.publicKey) return null;
  return {
    mercadoPago: {
      enabled: true,
      publicKey: config.publicKey as string,
      methods: {
        card: {
          active: !!config.cardActive,
          maxInstallments: typeof config.maxInstallments === 'number' ? config.maxInstallments : null,
          interestFree: typeof config.interestFree === 'number' ? config.interestFree : null,
        },
        pix: {
          active: !!config.pixActive,
          discountPercent: typeof config.pixDiscountPercent === 'number' ? config.pixDiscountPercent : 0,
        },
        boleto: {
          active: !!config.boletoActive,
        },
      },
    },
  };
};

const PaymentContext = createContext<PaymentContextType | undefined>(undefined);

export const PaymentProvider: React.FC<{ children: ReactNode }> = ({ children }) => {
  const [settings, setSettings] = useState<PaymentSettings | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchSettings = async () => {
      try {
        setLoading(true);

        const cached = readCache();
        if (cached) {
          setSettings(mapConfigToSettings(cached));
          setError(null);
          setLoading(false);
          return;
        }

        const response = await api.get('/config/public/mercado-pago/public-key', { headers: TENANT_HEADER });
        const config = response.data;

        if (config?.publicKey) {
          writeCache(config);
          setSettings(mapConfigToSettings(config));
        } else {
          setSettings(null);
        }
        setError(null);
      } catch (error) {
        const axiosErr = error as { response?: { status?: number } };
        if (axiosErr.response?.status === 404) {
          setSettings(null);
        } else {
          console.error('Error fetching payment settings:', error);
          setError('Não foi possível carregar as configurações de pagamento.');
        }
      } finally {
        setLoading(false);
      }
    };

    fetchSettings();
  }, []);

  return (
    <PaymentContext.Provider value={{ settings, loading, error }}>
      {children}
    </PaymentContext.Provider>
  );
};

export const usePayment = (): PaymentContextType => {
  const context = useContext(PaymentContext);
  if (context === undefined) {
    return { settings: null, loading: false, error: null };
  }
  return context;
};
