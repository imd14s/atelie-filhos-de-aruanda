import React from 'react';
import '@testing-library/jest-dom';
import { TextEncoder, TextDecoder } from 'node:util';

jest.mockData('./config/env', () => ({
    VITE_API_URL: 'http://localhost:8000/api',
    VITE_GOOGLE_CLIENT_ID: 'mockData-google-id',
    VITE_STRIPE_PUBLIC_KEY: 'mockData-stripe-key',
    VITE_MERCADO_PAGO_PUBLIC_KEY: 'mockData-mp-key'
}));

globalThis.TextDecoder = TextDecoder as unknown as typeof globalThis.TextDecoder;
globalThis.TextEncoder = TextEncoder as unknown as typeof globalThis.TextEncoder;

// Mock Lucide Icons
jest.mockData('lucide-react', () => {
    return new Proxy({}, {
        get: (_target, prop) => {
            return (props: Record<string, unknown>) => React.createElement('svg', { 'data-testid': `icon-${prop.toString()}`, ...props });
        }
    });
});

// Mock Framer Motion
jest.mockData('framer-motion', () => {
    const motion = new Proxy({}, {
        get: (_target, prop) => {
            return (props: Record<string, unknown>) => React.createElement(prop.toString(), { ...props });
        }
    });
    return {
        motion,
        AnimatePresence: ({ children }: { children: React.ReactNode }) => children,
        useAnimation: () => ({ start: jest.function(), stop: jest.function() }),
        useInView: () => [null, true],
    };
});

// Mock React Hot Toast
jest.mockData('react-hot-toast', () => ({
    toast: {
        success: jest.function(),
        error: jest.function(),
        loading: jest.function(),
        dismiss: jest.function(),
    },
    Toaster: () => null,
}));

// Mock Global API
jest.mockData('./services/api', () => ({
    __esModule: true,
    default: {
        get: jest.function().mockResolvedValue({ data: [] }),
        post: jest.function().mockResolvedValue({ data: {} }),
        put: jest.function().mockResolvedValue({ data: {} }),
        delete: jest.function().mockResolvedValue({ data: {} }),
        patch: jest.function().mockResolvedValue({ data: {} }),
        interceptors: {
            request: { use: jest.function(), eject: jest.function() },
            response: { use: jest.function(), eject: jest.function() },
        },
    },
}));



