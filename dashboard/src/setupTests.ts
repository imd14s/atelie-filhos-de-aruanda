import '@testing-library/jest-dom';

import { TextEncoder, TextDecoder } from 'util';

// Define import.meta for Jest BEFORE any imports
Object.defineProperty(globalThis, 'importMeta', {
    value: {
        env: {
            VITE_API_URL: 'http://localhost:8000/api',
            VITE_APP_TITLE: 'Ateliê Filhos de Aruanda'
        }
    },
    writable: true
});

// Mock axios module BEFORE any other imports that might use it
jest.mock('./api/axios', () => ({
    api: {
        get: jest.fn(() => Promise.resolve({ data: {} })),
        post: jest.fn(() => Promise.resolve({ data: {} })),
        put: jest.fn(() => Promise.resolve({ data: {} })),
        patch: jest.fn(() => Promise.resolve({ data: {} })),
        delete: jest.fn(() => Promise.resolve({ data: {} })),
        defaults: {
            headers: {
                common: {}
            }
        }
    }
}));

jest.mock('./utils/imageUtils', () => ({
    getImageUrl: jest.fn((url: string) => url),
    uploadImage: jest.fn(),
    deleteImage: jest.fn()
}));

jest.mock('./services/affiliateAdminService', () => ({
    AffiliateAdminService: {
        getAffiliates: jest.fn(),
        getAllAffiliatesMetrics: jest.fn(),
        approveAffiliate: jest.fn(),
        rejectAffiliate: jest.fn(),
        updateCommission: jest.fn(),
        updateCoupon: jest.fn(),
        suspendAffiliate: jest.fn(),
        reinstateAffiliate: jest.fn(),
        getCommissions: jest.fn(),
    }
}));

interface GlobalExtensions {
    ResizeObserver: {
        new (): ResizeObserver;
        prototype: ResizeObserver;
    };
    TextEncoder: typeof TextEncoder;
    TextDecoder: typeof TextDecoder;
    crypto: {
        randomUUID: () => string;
        subtle: SubtleCrypto;
        getRandomValues: <T extends ArrayBufferView | null>(array: T) => T;
    };
}

const global = globalThis as unknown as GlobalExtensions & typeof globalThis;

// TextEncoder/TextDecoder are global in modern environments
// but need to be explicitly set for JSDom environment
global.TextEncoder = TextEncoder;
global.TextDecoder = TextDecoder;

// Mock ResizeObserver
global.ResizeObserver = class ResizeObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
};

// Mock window.scrollTo
if (globalThis.window) {
  Object.defineProperty(globalThis.window, 'scrollTo', { value: jest.fn(), writable: true });
}


// Mock URL and crypto for JSDOM
const mockCreateObjectURL = jest.fn(() => 'blob:mock-url');
const mockRevokeObjectURL = jest.fn();

if (typeof URL !== 'undefined') {
  try {
    Object.defineProperty(URL, 'createObjectURL', { value: mockCreateObjectURL, configurable: true, writable: true });
    Object.defineProperty(URL, 'revokeObjectURL', { value: mockRevokeObjectURL, configurable: true, writable: true });
  } catch {
    // Silent catch
  }
}

if (typeof window !== 'undefined' && window.URL) {
  Object.defineProperty(window.URL, 'createObjectURL', { value: mockCreateObjectURL, configurable: true, writable: true });
  Object.defineProperty(window.URL, 'revokeObjectURL', { value: mockRevokeObjectURL, configurable: true, writable: true });
}

if (!global.crypto) {
  global.crypto = {
    randomUUID: () => '00000000-0000-0000-0000-000000000000' as `${string}-${string}-${string}-${string}-${string}`,
    subtle: {} as SubtleCrypto,
    getRandomValues: <T extends ArrayBufferView | null>(array: T) => array
  };
} else if (!global.crypto.randomUUID) {
  global.crypto.randomUUID = () => '00000000-0000-0000-0000-000000000000' as `${string}-${string}-${string}-${string}-${string}`;
}

