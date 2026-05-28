import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { PaymentPage } from './PaymentPage';
import { AdminProviderService } from '../../services/AdminProviderService';
import type { AdminServiceProvider } from '../../types/store-settings';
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


// Mock MercadoPagoForm to avoid deep testing it here
jest.mock('./components/MercadoPagoForm', () => ({
    MercadoPagoForm: ({ onSave }: { onSave: (config: Record<string, unknown>) => void }) => (
        <button onClick={() => onSave({ 
            identification: { name: 'test', active: true, currency: 'BRL', market: 'BR' },
            webhooks: { url: '', secret: '', events: [], validateSignature: false },
            methods: { discovered: [], enabled: { card: { active: true, maxInstallments: 12, interestFree: 0, binaryMode: false, autoCapture: true }, pix: { active: true, expirationMinutes: 30, discountPercent: 0 }, boleto: { active: false, daysToExpiration: 3 } } },
            globalRules: { idempotency: true, strategy: 'uuid_per_attempt' },
            payerData: { name: 'optional', document: 'optional' }
        } as Record<string, unknown>)}>
            Mock Save MP Config
        </button>
    )
}));

describe('PaymentPage Component', () => {
    const mockProviders = [
        { id: '1', name: 'Mercado Pago', code: 'MERCADO_PAGO', enabled: true, serviceType: 'PAYMENT' },
        { id: '2', name: 'PIX Standalone', code: 'PIX', enabled: true, serviceType: 'PAYMENT' } // Should be filtered out
    ];

    beforeEach(() => {
        jest.clearAllMocks();
        (AdminProviderService.listProviders as jest.Mock).mockResolvedValue(mockProviders as AdminServiceProvider[]);
    });

    it('should render payment providers correctly and filter out standalone PIX', async () => {
        render(<PaymentPage />);

        expect(await screen.findByText('Mercado Pago')).toBeInTheDocument();
        expect(screen.queryByText('PIX Standalone')).toBeNull();
    });

    it('should open MercadoPagoForm and save config', async () => {
        (AdminProviderService.getProviderConfig as jest.Mock).mockResolvedValue(null);
        (AdminProviderService.saveProviderConfig as jest.Mock).mockResolvedValue({} as never);
        render(<PaymentPage />);

        const configButton = await screen.findByText('Configurar');
        fireEvent.click(configButton);

        const mockSaveButton = await screen.findByText('Mock Save MP Config');
        fireEvent.click(mockSaveButton);

        await waitFor(() => {
            expect(AdminProviderService.saveProviderConfig).toHaveBeenCalled();
        });
    });

    it('shows the loading skeleton while providers are being fetched', () => {
        (AdminProviderService.listProviders as jest.Mock).mockReturnValue(new Promise(() => {}));
        const { container } = render(<PaymentPage />);
        expect(container.querySelector('[data-testid="payment-settings-loading"]')).toBeInTheDocument();
    });

    it('renders empty state when no payment providers exist', async () => {
        (AdminProviderService.listProviders as jest.Mock).mockResolvedValue([]);
        render(<PaymentPage />);
        expect(await screen.findByTestId('payment-settings-loaded')).toBeInTheDocument();
        expect(screen.queryByText('Mercado Pago')).toBeNull();
    });

    it('surfaces a save error without crashing the page', async () => {
        (AdminProviderService.getProviderConfig as jest.Mock).mockResolvedValue(null);
        (AdminProviderService.saveProviderConfig as jest.Mock).mockRejectedValue(new Error('500: provider down'));
        render(<PaymentPage />);

        const configButton = await screen.findByText('Configurar');
        fireEvent.click(configButton);

        const mockSaveButton = await screen.findByText('Mock Save MP Config');
        fireEvent.click(mockSaveButton);

        await waitFor(() => {
            expect(AdminProviderService.saveProviderConfig).toHaveBeenCalled();
        });
        expect(await screen.findByText('Mercado Pago')).toBeInTheDocument();
    });
});
