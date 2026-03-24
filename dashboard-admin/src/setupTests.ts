import '@testing-library/jest-dom';



// TextEncoder/TextDecoder are global in modern environments
// but need to be explicitly set for JSDom environment
(globalThis as unknown as Record<string, unknown>).TextEncoder = TextEncoder;
(globalThis as unknown as Record<string, unknown>).TextDecoder = TextDecoder;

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

const g = globalThis as unknown as GlobalExtensions & typeof globalThis;

// Mock ResizeObserver
g.ResizeObserver = class ResizeObserver {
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

if (!g.crypto) {
  g.crypto = {
    randomUUID: () => '00000000-0000-0000-0000-000000000000' as `${string}-${string}-${string}-${string}-${string}`,
    subtle: {} as SubtleCrypto,
    getRandomValues: <T extends ArrayBufferView | null>(array: T) => array
  };
} else if (!g.crypto.randomUUID) {
  g.crypto.randomUUID = () => '00000000-0000-0000-0000-000000000000' as `${string}-${string}-${string}-${string}-${string}`;
}

