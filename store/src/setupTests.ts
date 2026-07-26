import React from 'react';
import '@testing-library/jest-dom';
import { TextEncoder, TextDecoder } from 'node:util';

jest.mock('./config/env', () => ({
    VITE_API_URL: 'http://localhost:8000/api',
    VITE_GOOGLE_CLIENT_ID: 'mock-google-id',
    VITE_STRIPE_PUBLIC_KEY: 'mock-stripe-key',
    VITE_MERCADO_PAGO_PUBLIC_KEY: 'mock-mp-key'
}));

globalThis.TextDecoder = TextDecoder as unknown as typeof globalThis.TextDecoder;
globalThis.TextEncoder = TextEncoder as unknown as typeof globalThis.TextEncoder;

// Mock Lucide Icons
jest.mock('lucide-react', () => {
    return new Proxy({}, {
        get: (_target, prop) => {
            return (props: Record<string, unknown>) => React.createElement('svg', { 'data-testid': `icon-${prop.toString()}`, ...props });
        }
    });
});

// Mock Framer Motion
jest.mock('framer-motion', () => {
    const motion = new Proxy({}, {
        get: (_target, prop) => {
            return (props: Record<string, unknown>) => React.createElement(prop.toString(), { ...props });
        }
    });
    return {
        motion,
        AnimatePresence: ({ children }: { children: React.ReactNode }) => children,
        useAnimation: () => ({ start: jest.fn(), stop: jest.fn() }),
        useInView: () => [null, true],
    };
});

// Mock React Hot Toast
jest.mock('react-hot-toast', () => ({
    toast: {
        success: jest.fn(),
        error: jest.fn(),
        loading: jest.fn(),
        dismiss: jest.fn(),
    },
    Toaster: () => null,
}));

// Mock Global API
jest.mock('./services/api', () => ({
    __esModule: true,
    default: {
        get: jest.fn().mockResolvedValue({ data: [] }),
        post: jest.fn().mockResolvedValue({ data: {} }),
        put: jest.fn().mockResolvedValue({ data: {} }),
        delete: jest.fn().mockResolvedValue({ data: {} }),
        patch: jest.fn().mockResolvedValue({ data: {} }),
        interceptors: {
            request: { use: jest.fn(), eject: jest.fn() },
            response: { use: jest.fn(), eject: jest.fn() },
        },
    },
    resetSessionFlag: jest.fn(),
}));

// Mock IntersectionObserver
class MockIntersectionObserver {
    observe = jest.fn();
    unobserve = jest.fn();
    disconnect = jest.fn();
}
Object.defineProperty(globalThis, 'IntersectionObserver', {
    writable: true,
    value: MockIntersectionObserver,
});
