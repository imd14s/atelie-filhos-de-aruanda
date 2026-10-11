import { render, screen, waitFor } from '../test-utils';
import FreeShippingBanner from './FreeShippingBanner';
import { orderService } from '../services/orderService';

import React from 'react';

// Mock
jest.mock('../services/orderService', () => ({
    orderService: {
        getFreeShippingThreshold: jest.fn()
    }
}));

const mockGetFreeShippingThreshold = orderService.getFreeShippingThreshold as jest.Mock;

describe('FreeShippingBanner', () => {
    beforeEach(() => {
        jest.clearAllMocks();
    });

    it('exibe o banner com o valor do limite quando há frete grátis configurado', async () => {
        mockGetFreeShippingThreshold.mockResolvedValue(250);

        render(<FreeShippingBanner />);

        await waitFor(() => {
            expect(screen.getByText(/na compra de R\$ 250,00/)).toBeInTheDocument();
        });
    });

    it('não renderiza nada quando não há frete grátis (threshold nulo)', async () => {
        mockGetFreeShippingThreshold.mockResolvedValue(null);

        render(<FreeShippingBanner />);

        await waitFor(() => {
            expect(screen.queryByText(/Frete Grátis/)).not.toBeInTheDocument();
            expect(screen.queryByText('Consultar CEP')).not.toBeInTheDocument();
        });
    });

    it('não renderiza nada quando o frete grátis está desativado (threshold zero)', async () => {
        mockGetFreeShippingThreshold.mockResolvedValue(0);

        render(<FreeShippingBanner />);

        await waitFor(() => {
            expect(screen.queryByText(/Frete Grátis/)).not.toBeInTheDocument();
            expect(screen.queryByText('Consultar CEP')).not.toBeInTheDocument();
        });
    });

    it('não renderiza nada quando a consulta ao limite falha', async () => {
        mockGetFreeShippingThreshold.mockRejectedValue(new Error('network error'));

        render(<FreeShippingBanner />);

        await waitFor(() => {
            expect(screen.queryByText(/Frete Grátis/)).not.toBeInTheDocument();
            expect(screen.queryByText('Consultar CEP')).not.toBeInTheDocument();
        });
    });
});
