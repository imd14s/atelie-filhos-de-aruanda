import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { PaymentPage } from './PaymentPage';
import { AdminProviderService } from '../../services/AdminProviderService';
import type { AdminServiceProvider } from '../../types/store-settings';
import { describe, it, expect, vi, beforeEach } from 'vitest';

// Mock AdminProviderService
vi.mock('../../services/AdminProviderService', () => ({
    AdminProviderService: {
        listProviders: vi.fn(),
        toggleProvider: vi.fn(),
        getProviderConfig: vi.fn(),
        saveProviderConfig: vi.fn(),
        createProvider: vi.fn(),
        deleteProvider: vi.fn(),
    }
}));


// Mock MercadoPagoForm to avoid deep testing it here
vi.mock('./components/MercadoPagoForm', () => ({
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
        vi.clearAllMocks();
        vi.mocked(AdminProviderService.listProviders).mockResolvedValue(mockProviders as AdminServiceProvider[]);
    });

    it('should render payment providers correctly and filter out standalone PIX', async () => {
        render(<PaymentPage />);

        expect(await screen.findByText('Mercado Pago')).toBeInTheDocument();
        expect(screen.queryByText('PIX Standalone')).toBeNull();
    });

    it('should open MercadoPagoForm and save config', async () => {
        vi.mocked(AdminProviderService.getProviderConfig).mockResolvedValue(null);
        vi.mocked(AdminProviderService.saveProviderConfig).mockResolvedValue({} as never);
        render(<PaymentPage />);

        const configButton = await screen.findByText('Configurar');
        fireEvent.click(configButton);

        const mockSaveButton = await screen.findByText('Mock Save MP Config');
        fireEvent.click(mockSaveButton);

        await waitFor(() => {
            expect(AdminProviderService.saveProviderConfig).toHaveBeenCalled();
        });
    });
});
