/* eslint-disable react-refresh/only-export-components */
import React, { type ReactElement } from 'react';
// Mock URL and crypto for JSDOM
if (typeof window !== 'undefined') {
    window.URL.createObjectURL = jest.fn(() => 'blob:mock-url');
    window.URL.revokeObjectURL = jest.fn();
}

interface MockGlobal {
    crypto?: {
        randomUUID: () => string;
    };
    URL: typeof URL;
}

const global = globalThis as unknown as MockGlobal;
if (!global.crypto) {
    global.crypto = {
        randomUUID: () => `mock-uuid-${Math.random()}`
    };
} else if (!global.crypto.randomUUID) {
    global.crypto.randomUUID = () => `mock-uuid-${Math.random()}`;
}
import { render, type RenderOptions } from '@testing-library/react';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { TenantProvider } from './context/TenantContext';

// Mock API
jest.mock('./api/axios', () => ({
    api: {
        post: jest.fn(() => Promise.resolve({ data: {} })),
        get: jest.fn(() => Promise.resolve({ data: {} })),
        defaults: {
            headers: {
                common: {}
            }
        }
    }
}));

// Mock ImageUtils to avoid import.meta errors in Jest
jest.mock('./utils/imageUtils', () => ({
    getImageUrl: jest.fn((url) => url),
}));

interface RichTextEditorProps {
    value: string;
    onChange: (value: string) => void;
    label?: string;
    testId?: string;
}

// Mock RichTextEditor to avoid ESM/Lodash-es issues in Jest
jest.mock('./components/common/RichTextEditor', () => ({
    RichTextEditor: ({ value, onChange, label, testId }: RichTextEditorProps) => {
        const id = testId || (label ? `editor-${label.toLowerCase().replace(/\s+/g, '-')}` : 'description');
        return (
            <div>
                {label && <label htmlFor={id}>{label}</label>}
                <textarea 
                    id={id}
                    data-testid={id}
                    value={value || ''} 
                    onChange={(_event) => onChange(_event.target.value)} 
                />
            </div>
        );
    },
}));

// Mock Services
jest.mock('./services/TenantService', () => ({
    TenantService: {
        getAll: jest.fn(() => Promise.resolve([])),
        getById: jest.fn(),
        create: jest.fn(),
        update: jest.fn(),
        delete: jest.fn(),
    }
}));

jest.mock('./services/CategoryService', () => ({
    CategoryService: {
        getAll: jest.fn(() => Promise.resolve([])),
        create: jest.fn(),
        update: jest.fn(),
        delete: jest.fn(),
    }
}));

jest.mock('./services/AdminProviderService', () => ({
    AdminProviderService: {
        listProviders: jest.fn(() => Promise.resolve([])),
        toggleProvider: jest.fn(),
        getProviderConfig: jest.fn(),
        saveProviderConfig: jest.fn(),
    }
}));

jest.mock('./services/ProductService', () => ({
  ProductService: {
    getAll: jest.fn(() => Promise.resolve([])),
    getById: jest.fn(),
    create: jest.fn(),
    createJson: jest.fn(),
    update: jest.fn(),
    updateJson: jest.fn(),
    delete: jest.fn(),
    toggleActive: jest.fn(),
    toggleAlert: jest.fn(),
    generateDescription: jest.fn(),
  }
}));

jest.mock('./services/StockAlertService', () => ({
    StockAlertService: {
        getSettings: jest.fn(() => Promise.resolve({ threshold: 10, email: '', enabled: true, priorities: [] })),
        updateSettings: jest.fn(),
    }
}));

const AllTheProviders = ({ children }: { children: React.ReactNode }) => {
    return (
        <AuthProvider>
            <TenantProvider>
                <ToastProvider>
                    {children}
                </ToastProvider>
            </TenantProvider>
        </AuthProvider>
    );
};

const customRender = (
  element: ReactElement,
  options?: Omit<RenderOptions, 'wrapper'>,
) => render(element, { wrapper: AllTheProviders, ...options });

// Re-export mocked API
import { api } from './api/axios';
const mockedApi = api as jest.Mocked<typeof api>;

export * from '@testing-library/react';
export { customRender as render };
export { mockedApi as api };
