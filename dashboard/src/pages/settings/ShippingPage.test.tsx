import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { ShippingPage } from './ShippingPage';
import { AdminProviderService } from '../../services/AdminProviderService';
import type { AdminServiceProvider, ProviderConfig } from '../../types/store-settings';
// Mock AdminProviderService
jest.mock('../../services/AdminProviderService', () => ({
    AdminProviderService: {
        listProviders: jest.fn(),
        toggleProvider: jest.fn(),
        getProviderConfig: jest.fn(),
        saveProviderConfig: jest.fn(),
        createProvider: jest.fn(),
        deleteProvider: jest.fn(),
    }
}));


describe('ShippingPage Component', () => {
    const mockProviders = [
        { id: '1', name: 'Correios', code: 'CORREIOS', enabled: true, serviceType: 'SHIPPING' },
        { id: '2', name: 'Jadlog', code: 'JADLOG', enabled: false, serviceType: 'SHIPPING' }
    ];

    beforeEach(() => {
        jest.clearAllMocks();
        (AdminProviderService.listProviders as jest.Mock).mockResolvedValue(mockProviders as AdminServiceProvider[]);
    });

    it('should render shipping providers correctly', async () => {
        render(<ShippingPage />);

        expect(await screen.findByText('Correios')).toBeInTheDocument();
        expect(screen.getByText('Jadlog')).toBeInTheDocument();
        expect(screen.getByText('Operacional')).toBeInTheDocument();
        expect(screen.getByText('Inativo')).toBeInTheDocument();
    });

    it('should toggle provider status', async () => {
        (AdminProviderService.toggleProvider as jest.Mock).mockResolvedValue({ 
            ...mockProviders[0], 
            enabled: false 
        } as AdminServiceProvider);
        render(<ShippingPage />);

        const toggles = await screen.findAllByRole('checkbox');
        fireEvent.click(toggles[0]);

        await waitFor(() => {
            expect(AdminProviderService.toggleProvider).toHaveBeenCalledWith('1', false);
        });
    });

    it('should open config editor and save config', async () => {
        (AdminProviderService.getProviderConfig as jest.Mock).mockResolvedValue({ providerId: '1', configJson: '{"key": "value"}', environment: 'PRODUCTION' } as ProviderConfig);
        (AdminProviderService.saveProviderConfig as jest.Mock).mockResolvedValue({} as never);

        render(<ShippingPage />);

        const configButtons = await screen.findAllByText('Configurar');
        fireEvent.click(configButtons[0]);

        expect(await screen.findByText(/Configurado via .env no servidor/i)).toBeInTheDocument();

        const textArea = screen.getByPlaceholderText('{ "apiKey": "...", "token": "..." }');
        fireEvent.change(textArea, { target: { value: '{"key": "updated"}' } });

        const saveButton = screen.getByText('Salvar Alterações');
        fireEvent.click(saveButton);

        await waitFor(() => {
            expect(AdminProviderService.saveProviderConfig).toHaveBeenCalledWith(expect.objectContaining({
                providerId: '1',
                configJson: '{"key":"updated"}'
            }));
        });
    });
});
