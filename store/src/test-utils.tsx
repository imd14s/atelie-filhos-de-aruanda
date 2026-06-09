/* eslint-disable react-refresh/only-export-components */
import React, { ReactElement } from 'react';
import { render, RenderOptions } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { ToastProvider } from './context/ToastContext';
import { HelmetProvider } from 'react-helmet-async';
import { FavoritesProvider } from './context/FavoritesContext';
import { PaymentProvider } from './context/PaymentContext';
import { InstallmentRateProvider } from './context/InstallmentRateContext';

const AllTheProviders = ({ children }: { children: React.ReactNode }) => {
    return (
        <HelmetProvider>
            <MemoryRouter>
                <PaymentProvider>
                    <InstallmentRateProvider>
                        <FavoritesProvider>
                            <ToastProvider>
                                {children}
                            </ToastProvider>
                        </FavoritesProvider>
                    </InstallmentRateProvider>
                </PaymentProvider>
            </MemoryRouter>
        </HelmetProvider>
    );
};

const customRender = (uiState: ReactElement,
    options?: Omit<RenderOptions, 'wrapper'>,
) => render(uiState, { wrapper: AllTheProviders, ...options });

export * from '@testing-library/react';
export { customRender as render };
