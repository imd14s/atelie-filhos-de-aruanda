import '@testing-library/jest-dom';

const g = (globalThis as any);

// Mock ResizeObserver
global.ResizeObserver = class ResizeObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
};

// Mock window.scrollTo
Object.defineProperty(global.window, 'scrollTo', { value: jest.fn(), writable: true });

// Mock TextEncoder/TextDecoder if missing
if (typeof g.TextEncoder === 'undefined') {
  try {
    const { TextEncoder, TextDecoder } = require('util');
    g.TextEncoder = TextEncoder;
    g.TextDecoder = TextDecoder;
  } catch (e) {
    // Fallback if util is not available (rare in Node)
  }
}

// Mock URL and crypto for JSDOM
const mockCreateObjectURL = jest.fn(() => 'blob:mock-url');
const mockRevokeObjectURL = jest.fn();

if (typeof URL !== 'undefined') {
  try {
    Object.defineProperty(URL, 'createObjectURL', { value: mockCreateObjectURL, configurable: true, writable: true });
    Object.defineProperty(URL, 'revokeObjectURL', { value: mockRevokeObjectURL, configurable: true, writable: true });
  } catch (e) {
    (URL as any).createObjectURL = mockCreateObjectURL;
    (URL as any).revokeObjectURL = mockRevokeObjectURL;
  }
}

if (typeof window !== 'undefined' && window.URL) {
  (window.URL as any).createObjectURL = mockCreateObjectURL;
  (window.URL as any).revokeObjectURL = mockRevokeObjectURL;
}

if (!g.crypto) {
  g.crypto = {
    randomUUID: () => `mock-uuid-${Math.random()}`
  };
} else if (!g.crypto.randomUUID) {
  g.crypto.randomUUID = () => `mock-uuid-${Math.random()}`;
}

