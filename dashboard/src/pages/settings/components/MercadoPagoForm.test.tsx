import { render, screen, fireEvent } from '../../../test-utils';
import { MercadoPagoForm } from './MercadoPagoForm';
import type { MercadoPagoConfig } from '../../../types/store-settings';

const writeText = jest.fn();
Object.assign(navigator, { clipboard: { writeText } });

function baseConfig(overrides: Partial<MercadoPagoConfig> = {}): Partial<MercadoPagoConfig> {
    return {
        identification: { name: 'MP Principal', active: true, currency: 'BRL', market: 'BR' },
        mode: 'production',
        webhooks: { url: '', secret: '', events: ['payment.created'], validateSignature: true },
        methods: {
            discovered: [],
            enabled: {
                card: { active: false, maxInstallments: 12, interestFree: 3, autoCapture: true, binaryMode: false, descriptor: '' },
                pix: { active: false, expirationMinutes: 30, discountPercent: 0, instructions: '' },
                boleto: { active: false, daysToExpiration: 3, instructions: '' },
            },
        },
        globalRules: { idempotency: true, strategy: 'uuid_per_attempt', timeout: 30 },
        payerData: { name: 'required', document: 'required' },
        ...overrides,
    };
}

describe('MercadoPagoForm', () => {
    let onSave: jest.Mock;
    let onCancel: jest.Mock;

    beforeEach(() => {
        onSave = jest.fn();
        onCancel = jest.fn();
        writeText.mockClear();
    });

    it('renders the methods section by opening it', () => {
        render(<MercadoPagoForm initialConfig={baseConfig()} onSave={onSave} onCancel={onCancel} />);

        fireEvent.click(screen.getByText('2. O que aceitar na loja?'));

        expect(screen.getByText('Aceitar PIX')).toBeInTheDocument();
        expect(screen.getByText('Aceitar Cartão')).toBeInTheDocument();
    });

    it('toggles PIX active when user clicks the option', () => {
        render(<MercadoPagoForm initialConfig={baseConfig()} onSave={onSave} onCancel={onCancel} />);
        fireEvent.click(screen.getByText('2. O que aceitar na loja?'));

        fireEvent.click(screen.getByText('Aceitar PIX'));
        fireEvent.click(screen.getByText('Salvar Mudanças'));

        expect(onSave).toHaveBeenCalledTimes(1);
        const saved = onSave.mock.calls[0][0] as MercadoPagoConfig;
        expect(saved.methods.enabled.pix.active).toBe(true);
    });

    it('updates the PIX discount percent input', () => {
        render(<MercadoPagoForm initialConfig={baseConfig()} onSave={onSave} onCancel={onCancel} />);
        fireEvent.click(screen.getByText('2. O que aceitar na loja?'));

        const input = screen.getByPlaceholderText('0') as HTMLInputElement;
        fireEvent.change(input, { target: { value: '7' } });
        fireEvent.click(screen.getByText('Salvar Mudanças'));

        const saved = onSave.mock.calls[0][0] as MercadoPagoConfig;
        expect(saved.methods.enabled.pix.discountPercent).toBe(7);
    });

    it('rejects http webhook URL and shows error', () => {
        render(<MercadoPagoForm initialConfig={baseConfig()} onSave={onSave} onCancel={onCancel} />);
        fireEvent.click(screen.getByText('3. Configurações Técnicas'));

        const input = screen.getByPlaceholderText('https://api.seudominio.com.br') as HTMLInputElement;
        fireEvent.change(input, { target: { value: 'http://insecure.example.com' } });

        expect(screen.getByText(/HTTPS/i)).toBeInTheDocument();

        fireEvent.click(screen.getByText('Salvar Mudanças'));
        expect(onSave).not.toHaveBeenCalled();
    });

    it('rejects private/localhost webhook URL and shows error', () => {
        render(<MercadoPagoForm initialConfig={baseConfig()} onSave={onSave} onCancel={onCancel} />);
        fireEvent.click(screen.getByText('3. Configurações Técnicas'));

        const input = screen.getByPlaceholderText('https://api.seudominio.com.br') as HTMLInputElement;
        fireEvent.change(input, { target: { value: 'https://localhost' } });

        expect(screen.getByText(/Host não permitido/i)).toBeInTheDocument();

        fireEvent.click(screen.getByText('Salvar Mudanças'));
        expect(onSave).not.toHaveBeenCalled();
    });

    it('accepts a valid HTTPS webhook URL and saves', () => {
        render(<MercadoPagoForm initialConfig={baseConfig()} onSave={onSave} onCancel={onCancel} />);
        fireEvent.click(screen.getByText('3. Configurações Técnicas'));

        const input = screen.getByPlaceholderText('https://api.seudominio.com.br') as HTMLInputElement;
        fireEvent.change(input, { target: { value: 'https://api.example.com' } });

        fireEvent.click(screen.getByText('Salvar Mudanças'));
        expect(onSave).toHaveBeenCalledTimes(1);
        const saved = onSave.mock.calls[0][0] as MercadoPagoConfig;
        expect(saved.webhooks.url).toContain('api.example.com/api/webhooks/mercadopago');
    });

    it('copies the webhook URL when copy button is clicked', () => {
        render(<MercadoPagoForm
            initialConfig={baseConfig({ webhooks: { url: 'https://api.example.com/api/webhooks/mercadopago', secret: '', events: [], validateSignature: true } })}
            onSave={onSave}
            onCancel={onCancel}
        />);
        fireEvent.click(screen.getByText('3. Configurações Técnicas'));

        fireEvent.click(screen.getByTitle('Copiar URL Final'));
        expect(writeText).toHaveBeenCalledWith('https://api.example.com/api/webhooks/mercadopago');
    });

    it('invokes onCancel when cancel button is clicked', () => {
        render(<MercadoPagoForm initialConfig={baseConfig()} onSave={onSave} onCancel={onCancel} />);

        fireEvent.click(screen.getByText('Cancelar'));
        expect(onCancel).toHaveBeenCalledTimes(1);
        expect(onSave).not.toHaveBeenCalled();
    });

    it('preserves identification name when editing other fields', () => {
        render(<MercadoPagoForm
            initialConfig={baseConfig({ identification: { name: 'Loja Principal', active: true, currency: 'BRL', market: 'BR' } })}
            onSave={onSave}
            onCancel={onCancel}
        />);
        fireEvent.click(screen.getByText('3. Configurações Técnicas'));

        fireEvent.click(screen.getByText('Salvar Mudanças'));
        const saved = onSave.mock.calls[0][0] as MercadoPagoConfig;
        expect(saved.identification.name).toBe('Loja Principal');
    });
});
