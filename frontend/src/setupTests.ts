import '@testing-library/jest-dom';
import { TextEncoder, TextDecoder } from 'node:util';

globalThis.TextEncoder = TextEncoder;
globalThis.TextDecoder = TextDecoder as any;

// Mock Lucide Icons
jest.mock('lucide-react', () => {
    const React = require('react');
    return new Proxy({}, {
        get: (target, prop) => {
            return (props: any) => React.createElement('svg', { 'data-testid': `icon-${prop.toString()}`, ...props });
        }
    });
});

// Mock Framer Motion
jest.mock('framer-motion', () => {
    const React = require('react');
    const motion = new Proxy({}, {
        get: (target, prop) => {
            return (props: any) => React.createElement(prop.toString(), { ...props });
        }
    });
    return {
        motion,
        AnimatePresence: ({ children }: any) => children,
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

